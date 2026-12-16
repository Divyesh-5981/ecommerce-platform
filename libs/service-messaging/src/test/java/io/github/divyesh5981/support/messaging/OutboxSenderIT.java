package io.github.divyesh5981.support.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import io.github.divyesh5981.support.test.PostgresContainer;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

/** Kafka is a stand-in here, because it has to fail at an exact moment. */
@SpringBootTest(
    webEnvironment = WebEnvironment.NONE,
    properties = {
      "spring.config.import=classpath:messaging.yaml",
      "spring.application.name=sender-test",
      "messaging.send-interval=1h"
    })
@Import(PostgresContainer.class)
class OutboxSenderIT {

  @Autowired private Outbox outbox;
  @Autowired private OutboxSender sender;
  @Autowired private TransactionTemplate transaction;
  @Autowired private JdbcClient jdbc;
  @Autowired private MeterRegistry metrics;
  @MockitoBean private KafkaTemplate<String, String> kafka;
  @MockitoBean private KafkaStart start;

  private final List<String> tried = new ArrayList<>();
  private String failing = "none";

  record Step(int number) {}

  @BeforeEach
  void saveThreeMessages() {
    jdbc.sql("DELETE FROM outbox").update();
    given(start.isDone()).willReturn(true);
    given(kafka.send(any(ProducerRecord.class)))
        .willAnswer(call -> {
          ProducerRecord<String, String> message = call.getArgument(0);
          tried.add(message.value());
          return message.value().equals(failing)
              ? CompletableFuture.failedFuture(new KafkaException("no answer"))
              : CompletableFuture.completedFuture(null);
        });
    transaction.executeWithoutResult(status -> {
      for (int number = 1; number <= 3; number++) {
        outbox.add("any", UUID.randomUUID(), new Step(number));
      }
    });
  }

  @Test
  void stopsAtTheFirstFailureSoNoMessageOvertakesAnother() {
    failing = step(2);

    sender.sendWaitingMessages();
    assertThat(tried).containsExactly(step(1), step(2));
    assertThat(waiting()).containsExactly(step(2), step(3));

    failing = "none";
    tried.clear();
    sender.sendWaitingMessages();
    assertThat(tried).containsExactly(step(2), step(3));
    assertThat(waiting()).isEmpty();
  }

  @Test
  void measuresHowLongTheOldestMessageHasBeenWaiting() {
    assertThat(age()).isBetween(0.0, 60.0);
    jdbc.sql("UPDATE outbox SET created_at = now() - interval '1 hour' WHERE body = ?")
        .param(step(1))
        .update();
    assertThat(age()).isCloseTo(3600.0, within(60.0));

    sender.sendWaitingMessages();
    assertThat(age()).isZero();
  }

  @Test
  void leavesTheWorkToAnotherCopyThatIsAlreadySending() {
    transaction.executeWithoutResult(status -> {
      jdbc.sql("SELECT pg_advisory_xact_lock(?)")
          .param(OutboxSender.ONE_SENDER_AT_A_TIME)
          .query()
          .singleRow();

      CompletableFuture.runAsync(sender::sendWaitingMessages).join();
    });

    assertThat(tried).isEmpty();
    assertThat(waiting()).hasSize(3);
  }

  @Test
  void waitsUntilTheTopicsExist() {
    given(start.isDone()).willReturn(false);

    sender.sendWaitingMessages();

    assertThat(tried).isEmpty();
  }

  private static String step(int number) {
    return "{\"number\":" + number + "}";
  }

  private List<String> waiting() {
    return jdbc.sql("SELECT body FROM outbox ORDER BY position").query(String.class).list();
  }

  @SpringBootApplication
  static class TestApplication {}

  private double age() {
    return metrics.get("outbox.oldest.age").gauge().value();
  }
}
