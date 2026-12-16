package io.github.divyesh5981.payment.payment;

import io.github.divyesh5981.support.metrics.OldestWaiting;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.stereotype.Component;

@Component
class PaymentMetrics implements MeterBinder {

  private final PaymentRepository payments;

  PaymentMetrics(PaymentRepository payments) {
    this.payments = payments;
  }

  @Override
  public void bindTo(MeterRegistry registry) {
    OldestWaiting.gauge(
            "payments.oldest.pending.age",
            "How long a payment has been waiting for a clear answer",
            payments::findOldestPending)
        .bindTo(registry);
    Gauge.builder(
            "payments.needing.review", () -> payments.countByStatus(PaymentStatus.NEEDS_REVIEW))
        .description("Payments that a person must compare with the records of the provider")
        .register(registry);
  }
}
