package io.github.divyesh5981.payment.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.payment.payment.TakePayment.Amount;
import io.github.divyesh5981.payment.support.IntegrationTest;
import io.github.divyesh5981.support.messaging.Outbox;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.micrometer.core.instrument.MeterRegistry;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

/** Plays several copies of the service. The job itself is switched off, so nobody else claims. */
@IntegrationTest
@TestPropertySource(properties = "payments.check-interval=1d")
class PaymentClaimIT {

  @Autowired private PaymentService payments;
  @Autowired private JdbcClient jdbc;
  @Autowired private KafkaProbe kafka;
  @Autowired private Outbox outbox;
  @Autowired private MeterRegistry metrics;
  @Autowired private TransactionTemplate transaction;

  private record NothingMoreBeforeThis() {}

  @BeforeEach
  void startWithoutPayments() {
    jdbc.sql("DELETE FROM payment").update();
  }

  @Test
  void givesEachPaymentToOneCopyOnly() throws Exception {
    int copies = 4;
    IntStream.range(0, 40).forEach(i -> newPayment());
    var start = new CyclicBarrier(copies);
    Callable<List<UUID>> copy =
        () -> {
          start.await();
          return Stream.generate(() -> payments.claim(5))
              .takeWhile(claimed -> !claimed.isEmpty())
              .flatMap(List::stream)
              .map(Payment::getId)
              .toList();
        };

    try (var threads = Executors.newFixedThreadPool(copies)) {
      List<UUID> claimed =
          threads.invokeAll(Stream.generate(() -> copy).limit(copies).toList()).stream()
              .map(Future::resultNow)
              .flatMap(List::stream)
              .toList();

      assertThat(claimed).hasSize(40).doesNotHaveDuplicates();
    }
  }

  @Test
  void givesThePaymentToAnotherCopyOnceTheClaimOfACrashedOneRanOut() {
    newPayment();
    UUID crashedWith = payments.claim(5).getFirst().getId();
    assertThat(payments.claim(5)).isEmpty();

    jdbc.sql("UPDATE payment SET next_attempt_at = now() - interval '1 second'").update();

    assertThat(payments.claim(5)).extracting(Payment::getId).containsExactly(crashedWith);
  }

  @Test
  void answersOnceWhenTwoCopiesGetTheResult() {
    UUID order = newPayment();
    UUID id = payments.claim(1).getFirst().getId();

    payments.succeeded(id, "ch_1");
    payments.succeeded(id, "ch_1");
    payments.refused(id);
    payments.tryLater(id);
    transaction.executeWithoutResult(
        status -> outbox.add(PaymentTopics.EVENTS, order, new NothingMoreBeforeThis()));

    assertThat(kafka.waitFor(PaymentTopics.EVENTS, order, 2))
        .extracting(KafkaProbe::typeOf)
        .containsExactly("PaymentSucceeded", "NothingMoreBeforeThis");
    assertThat(payments.claim(5)).isEmpty();
  }

  @Test
  void measuresHowLongAPaymentWaitsAndWhetherAPersonMustLook() {
    assertThat(measured("payments.oldest.pending.age")).isZero();
    newPayment();
    payments.claim(1);
    jdbc.sql(
            """
            UPDATE payment SET created_at = now() - interval '21 hours',
              first_attempt_at = now() - interval '21 hours', next_attempt_at = now()
            """)
        .update();
    assertThat(measured("payments.oldest.pending.age")).isCloseTo(75_600.0, within(60.0));
    assertThat(measured("payments.needing.review")).isZero();

    payments.claim(1);

    assertThat(measured("payments.oldest.pending.age")).isZero();
    assertThat(measured("payments.needing.review")).isEqualTo(1);
  }

  private double measured(String name) {
    return metrics.get(name).gauge().value();
  }

  private UUID newPayment() {
    UUID order = UUID.randomUUID();
    payments.accept(new TakePayment(order, new Amount(BigDecimal.TEN, "USD"), "pm_card_visa"));
    return order;
  }
}
