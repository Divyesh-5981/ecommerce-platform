package io.github.divyesh5981.payment.payment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.divyesh5981.payment.payment.TakePayment.Amount;
import io.github.divyesh5981.payment.provider.ChargeResult.Paid;
import io.github.divyesh5981.payment.provider.PaymentProvider;
import io.github.divyesh5981.support.tracing.Traces;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class PaymentJobTest {

  private final PaymentService payments = mock(PaymentService.class);
  private final PaymentProvider provider = mock(PaymentProvider.class);

  /** The provider answers only when both are waiting, so one after the other would never work. */
  @Test
  void doesNotWaitForASlowPaymentBeforeItStartsTheNext() {
    var bothAreWaiting = new CyclicBarrier(2);
    when(payments.claim(anyInt())).thenReturn(List.of(payment(), payment()));
    when(provider.charge(any(), anyLong(), any(), any()))
        .thenAnswer(call -> {
          bothAreWaiting.await(5, TimeUnit.SECONDS);
          return new Paid("ch_1");
        });
    var job = new PaymentJob(payments, provider, settings(), noTraces());

    job.startDuePayments();
    job.finishWhatIsRunning();

    verify(payments, times(2)).succeeded(any(), eq("ch_1"));
  }

  private static Payment payment() {
    var total = new Amount(BigDecimal.TEN, "USD");
    return new Payment(
        new TakePayment(UUID.randomUUID(), total, "pm_card_visa"), Instant.now(), null);
  }

  private static Traces noTraces() {
    return new Traces(Tracer.NOOP, Propagator.NOOP);
  }

  private static PaymentProperties settings() {
    Duration unused = Duration.ofSeconds(1);
    return new PaymentProperties(2, unused, unused, unused, unused);
  }
}
