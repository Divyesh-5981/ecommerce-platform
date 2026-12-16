package io.github.divyesh5981.payment.payment;

import io.github.divyesh5981.payment.provider.ChargeResult.Paid;
import io.github.divyesh5981.payment.provider.ChargeResult.Refused;
import io.github.divyesh5981.payment.provider.NoClearAnswerException;
import io.github.divyesh5981.payment.provider.PaymentProvider;
import io.github.divyesh5981.support.tracing.Traces;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

/** Tries every waiting payment on its own thread, so a slow one does not hold up the others. */
@Component
class PaymentJob {

  private static final Logger log = LoggerFactory.getLogger(PaymentJob.class);

  private final PaymentService payments;
  private final PaymentProvider provider;
  private final Traces traces;
  private final ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor();
  private final Semaphore places;

  PaymentJob(
      PaymentService payments,
      PaymentProvider provider,
      PaymentProperties settings,
      Traces traces) {
    this.payments = payments;
    this.provider = provider;
    this.traces = traces;
    this.places = new Semaphore(settings.atTheSameTime());
  }

  /** Claims only as many as can start at once. A claim that waits in line could run out. */
  @Scheduled(fixedDelayString = "${payments.check-interval}")
  void startDuePayments() {
    int free = places.availablePermits();
    if (free == 0) {
      return;
    }
    try {
      payments.claim(free).forEach(this::start);
    } catch (DataAccessException | TransactionException exception) {
      log.warn("Cannot look for payments now, will try again: {}", exception.getMessage());
    }
  }

  private void start(Payment payment) {
    places.acquireUninterruptibly();
    threads.execute(() -> {
      try {
        traces.continueFrom(payment.getTraceparent(), "try payment", () -> take(payment));
      } catch (DataAccessException | TransactionException exception) {
        log.warn(
            "Payment {} has an answer that we could not save, will ask again: {}",
            payment.getId(),
            exception.getMessage());
      } finally {
        places.release();
      }
    });
  }

  private void take(Payment payment) {
    try {
      var result =
          provider.charge(
              payment.getId(),
              payment.getTotal().smallestUnits(),
              payment.getTotal().currency().getCurrencyCode(),
              payment.getPaymentMethod());
      switch (result) {
        case Paid paid -> payments.succeeded(payment.getId(), paid.reference());
        case Refused refused -> payments.refused(payment.getId());
      }
    } catch (NoClearAnswerException exception) {
      log.warn(
          "No clear answer for payment {}, will ask again: {}",
          payment.getId(),
          exception.getMessage());
      payments.tryLater(payment.getId());
    }
  }

  @PreDestroy
  void finishWhatIsRunning() {
    threads.close();
  }
}
