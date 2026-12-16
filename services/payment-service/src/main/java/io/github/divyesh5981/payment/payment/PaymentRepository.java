package io.github.divyesh5981.payment.payment;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

interface PaymentRepository extends JpaRepository<Payment, UUID> {

  /** Skips rows that another copy is claiming right now, instead of waiting for it. */
  @NativeQuery(
      """
      SELECT * FROM payment
      WHERE status = 'PENDING' AND next_attempt_at <= :now
      ORDER BY next_attempt_at
      LIMIT :limit
      FOR UPDATE SKIP LOCKED
      """)
  List<Payment> lockDue(Instant now, int limit);

  @Query("SELECT min(p.createdAt) FROM Payment p WHERE p.status = PENDING")
  Optional<Instant> findOldestPending();

  long countByStatus(PaymentStatus status);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT p FROM Payment p WHERE p.id = :id")
  Payment lock(UUID id);
}
