package io.github.divyesh5981.payment.payment;

import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.support.messaging.Outbox;
import io.github.divyesh5981.support.tracing.Traces;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Every step is one short transaction. None of them is open while we wait for the provider. */
@Service
@Transactional
class PaymentService {

  private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

  private final PaymentRepository payments;
  private final Outbox outbox;
  private final PaymentProperties settings;
  private final Traces traces;

  PaymentService(
      PaymentRepository payments, Outbox outbox, PaymentProperties settings, Traces traces) {
    this.payments = payments;
    this.outbox = outbox;
    this.settings = settings;
    this.traces = traces;
  }

  void accept(TakePayment command) {
    payments.save(new Payment(command, Instant.now(), traces.current()));
  }

  /** The caller must try these now. If it crashes, they become due again by themselves. */
  List<Payment> claim(int limit) {
    Instant now = Instant.now();
    List<Payment> due = payments.lockDue(now, limit);
    due.forEach(payment -> {
      if (payment.wasFirstTriedBefore(now.minus(settings.repeatSafelyFor()))) {
        payment.askForReview();
        log.error(
            "Payment {} of order {} has no clear answer, and trying again could charge twice."
                + " Compare it with the records of the provider",
            payment.getId(),
            payment.getOrderId());
      } else {
        payment.claimUntil(now.plus(settings.claimFor()), now);
      }
    });
    return due.stream().filter(Payment::isPending).toList();
  }

  void succeeded(UUID id, String providerReference) {
    Payment payment = payments.lock(id);
    if (payment.hasNoClearAnswer()) {
      payment.succeed(providerReference);
      answer(payment, new PaymentSucceeded(payment.getOrderId()));
    }
  }

  void refused(UUID id) {
    Payment payment = payments.lock(id);
    if (payment.hasNoClearAnswer()) {
      payment.refuse();
      answer(payment, new PaymentRefused(payment.getOrderId()));
    }
  }

  void tryLater(UUID id) {
    Payment payment = payments.lock(id);
    if (payment.isPending()) {
      payment.tryAgainAt(
          Instant.now().plus(payment.pause(settings.firstPause(), settings.longestPause())));
    }
  }

  private void answer(Payment payment, Object event) {
    outbox.add(PaymentTopics.EVENTS, payment.getOrderId(), event);
  }
}
