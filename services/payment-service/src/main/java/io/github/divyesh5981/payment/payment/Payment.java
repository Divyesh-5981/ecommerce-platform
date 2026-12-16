package io.github.divyesh5981.payment.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.jspecify.annotations.Nullable;

/** Has no version, because every change locks the row first. */
@Entity
class Payment {

  /** Is also the idempotency key for the provider, so it must never change. */
  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID orderId;
  @Embedded private Money total;
  private String paymentMethod;

  @Enumerated(EnumType.STRING)
  private PaymentStatus status;

  private String providerReference;
  private int attempts;
  private Instant firstAttemptAt;
  private Instant nextAttemptAt;
  private @Nullable String traceparent;

  @CreationTimestamp
  @Column(updatable = false)
  private Instant createdAt;

  @UpdateTimestamp private Instant updatedAt;

  protected Payment() {}

  Payment(TakePayment command, Instant now, @Nullable String traceparent) {
    this.orderId = command.orderId();
    this.total = command.total().asMoney();
    this.paymentMethod = command.paymentMethod();
    this.status = PaymentStatus.PENDING;
    this.nextAttemptAt = now;
    this.traceparent = traceparent;
  }

  boolean isPending() {
    return status == PaymentStatus.PENDING;
  }

  boolean hasNoClearAnswer() {
    return status == PaymentStatus.PENDING || status == PaymentStatus.NEEDS_REVIEW;
  }

  /** Until then no other copy of this service touches the payment. */
  void claimUntil(Instant end, Instant now) {
    attempts++;
    if (firstAttemptAt == null) {
      firstAttemptAt = now;
    }
    nextAttemptAt = end;
  }

  boolean wasFirstTriedBefore(Instant time) {
    return firstAttemptAt != null && firstAttemptAt.isBefore(time);
  }

  void tryAgainAt(Instant time) {
    nextAttemptAt = time;
  }

  void succeed(String providerReference) {
    this.status = PaymentStatus.SUCCEEDED;
    this.providerReference = providerReference;
  }

  void refuse() {
    status = PaymentStatus.REFUSED;
  }

  void askForReview() {
    status = PaymentStatus.NEEDS_REVIEW;
  }

  /** Doubles with every attempt, so a provider in trouble is not flooded. */
  Duration pause(Duration first, Duration longest) {
    int doublings = Math.min(attempts - 1, 30);
    Duration pause = first.multipliedBy(1L << doublings);
    return pause.compareTo(longest) < 0 ? pause : longest;
  }

  UUID getId() {
    return id;
  }

  UUID getOrderId() {
    return orderId;
  }

  Money getTotal() {
    return total;
  }

  String getPaymentMethod() {
    return paymentMethod;
  }

  @Nullable String getTraceparent() {
    return traceparent;
  }
}
