package io.github.divyesh5981.support.messaging;

import static io.github.divyesh5981.support.test.KafkaProbe.headers;
import static io.github.divyesh5981.support.test.KafkaProbe.typeOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.support.test.KafkaContainers;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.PostgresContainer;
import io.github.divyesh5981.support.tracing.Traces;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(
    webEnvironment = WebEnvironment.NONE,
    properties = {
      "spring.config.import=classpath:messaging.yaml",
      "spring.application.name=messaging-test",
      "messaging.retry-delay=10ms"
    })
@Import({PostgresContainer.class, KafkaContainers.class})
class MessagingIT {

  private static final String OUT = "test.out";
  private static final String IN = "test.in";

  @Autowired private Outbox outbox;
  @Autowired private TransactionTemplate transaction;
  @Autowired private KafkaProbe kafka;
  @Autowired private JdbcClient jdbc;
  @Autowired private MeterRegistry metrics;
  @Autowired private Receiver receiver;
  @Autowired private Traces traces;
  @Autowired private ConfigurableApplicationContext application;

  private final UUID key = UUID.randomUUID();

  record Ping(UUID key, int number) {}

  @Test
  void sendsSavedMessagesInOrderAndEmptiesTheOutbox() {
    transaction.executeWithoutResult(
        status -> IntStream.range(0, 250).forEach(i -> outbox.add(OUT, key, new Ping(key, i))));

    List<ConsumerRecord<String, String>> sent = kafka.waitFor(OUT, key, 250);

    assertThat(sent)
        .extracting(ConsumerRecord::value)
        .containsExactlyElementsOf(IntStream.range(0, 250).mapToObj(this::ping).toList());
    assertThat(typeOf(sent.getFirst())).isEqualTo("Ping");
    await().untilAsserted(() -> assertThat(waiting()).isZero());
  }

  @Test
  void theTraceOfARequestGoesOnInTheMessageAndInTheServiceThatReceivesIt() {
    String trace = "4bf92f3577b34da6a3ce929d0e0e4736";
    traces.continueFrom(
        "00-" + trace + "-00f067aa0ba902b7-01",
        "request",
        () -> transaction.executeWithoutResult(status -> outbox.add(IN, key, new Ping(key, 1))));

    assertThat(headers(kafka.waitFor(IN, key, 1).getFirst(), Traces.HEADER))
        .singleElement()
        .asString()
        .contains(trace);
    await().untilAsserted(() -> assertThat(receiver.traceOf(key)).contains(trace));
  }

  @Test
  void sendsAMessageThatNoRequestHasCaused() {
    transaction.executeWithoutResult(status -> outbox.add(OUT, key, new Ping(key, 1)));

    assertThat(headers(kafka.waitFor(OUT, key, 1).getFirst(), Traces.HEADER)).isEmpty();
  }

  @Test
  void sendsNothingWhenTheTransactionIsRolledBack() {
    transaction.executeWithoutResult(status -> {
      outbox.add(OUT, key, new Ping(key, 1));
      status.setRollbackOnly();
    });
    transaction.executeWithoutResult(status -> outbox.add(OUT, key, new Ping(key, 2)));

    assertThat(kafka.waitFor(OUT, key, 1))
        .extracting(ConsumerRecord::value)
        .containsExactly(ping(2));
  }

  @Test
  void refusesAMessageOutsideATransaction() {
    assertThatThrownBy(() -> outbox.add(OUT, key, new Ping(key, 1)))
        .isInstanceOf(IllegalTransactionStateException.class);
  }

  @Test
  void handlesARepeatedMessageOnce() {
    UUID id = UUID.randomUUID();
    send(id, 1);
    send(id, 1);
    send(UUID.randomUUID(), 2);

    await().untilAsserted(() -> assertThat(receiver.handled(key)).contains(2));
    assertThat(receiver.handled(key)).containsExactly(1, 2);
  }

  @Test
  void aFailedTryDoesNotCountAsHandled() {
    receiver.failNext(key, 2, new IllegalStateException("short problem"));

    send(UUID.randomUUID(), 1);

    await().untilAsserted(() -> assertThat(receiver.handled(key)).containsExactly(1));
  }

  @Test
  void setsAMessageAsideThatAlwaysFailsAndGoesOnWithTheNext() {
    double before = metrics.get("messages.set.aside").counter().count();
    receiver.failNext(key, 4, new IllegalStateException("always"));

    send(UUID.randomUUID(), 1);
    send(UUID.randomUUID(), 2);

    assertThat(kafka.waitFor(IN + "-dlt", key, 1))
        .extracting(ConsumerRecord::value)
        .containsExactly(ping(1));
    await().untilAsserted(() -> assertThat(receiver.handled(key)).containsExactly(2));
    assertThat(metrics.get("messages.set.aside").counter().count()).isEqualTo(before + 1);
  }

  @Test
  void setsAnUnreadableMessageAside() {
    kafka.send(IN, key, UUID.randomUUID(), "Ping", "{broken");

    assertThat(kafka.waitFor(IN + "-dlt", key, 1)).hasSize(1);
  }

  @Test
  void keepsTryingWhileTheDatabaseIsDown() {
    receiver.failNext(key, 7, new QueryTimeoutException("database is down"));

    send(UUID.randomUUID(), 1);

    await().untilAsserted(() -> assertThat(receiver.handled(key)).containsExactly(1));
  }

  @Test
  void listensAgainAfterTheApplicationWasStoppedAndStarted() {
    application.stop();
    application.start();

    send(UUID.randomUUID(), 1);

    await().untilAsserted(() -> assertThat(receiver.handled(key)).containsExactly(1));
  }

  @Test
  void ignoresATypeItDoesNotKnow() {
    kafka.send(IN, key, UUID.randomUUID(), "SomethingNew", "{}");
    send(UUID.randomUUID(), 1);

    await().untilAsserted(() -> assertThat(receiver.handled(key)).containsExactly(1));
  }

  private void send(UUID id, int number) {
    kafka.send(IN, key, id, "Ping", ping(number));
  }

  private String ping(int number) {
    return "{\"key\":\"" + key + "\",\"number\":" + number + "}";
  }

  private long waiting() {
    return jdbc.sql("SELECT count(*) FROM outbox").query(Long.class).single();
  }

  @SpringBootApplication
  static class TestApplication {

    @Bean
    NewTopics out() {
      return Topics.withDeadLetters(OUT);
    }

    @Bean
    NewTopics in() {
      return Topics.withDeadLetters(IN);
    }

    @Bean
    Receiver receiver(Inbox inbox, Traces traces) {
      return new Receiver(inbox, traces);
    }
  }

  static class Receiver {

    private final Inbox inbox;
    private final Traces traces;
    private final Map<UUID, String> seenTraces = new ConcurrentHashMap<>();
    private final Map<UUID, Queue<Integer>> handled = new ConcurrentHashMap<>();
    private final Map<UUID, Failure> failures = new ConcurrentHashMap<>();

    private record Failure(AtomicInteger left, RuntimeException exception) {}

    Receiver(Inbox inbox, Traces traces) {
      this.inbox = inbox;
      this.traces = traces;
    }

    @KafkaListener(topics = IN)
    void receive(ConsumerRecord<String, String> message) {
      inbox.handleOnce(message, new MessageHandlers().on(Ping.class, this::handle));
    }

    void failNext(UUID key, int times, RuntimeException exception) {
      failures.put(key, new Failure(new AtomicInteger(times), exception));
    }

    List<Integer> handled(UUID key) {
      return List.copyOf(handled.getOrDefault(key, new ConcurrentLinkedQueue<>()));
    }

    String traceOf(UUID key) {
      return seenTraces.getOrDefault(key, "nothing received");
    }

    private void handle(Ping ping) {
      seenTraces.put(ping.key(), String.valueOf(traces.current()));
      Failure failure = failures.get(ping.key());
      if (failure != null && failure.left().getAndDecrement() > 0) {
        throw failure.exception();
      }
      handled.computeIfAbsent(ping.key(), any -> new ConcurrentLinkedQueue<>()).add(ping.number());
    }
  }
}
