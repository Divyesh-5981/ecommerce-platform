package io.github.divyesh5981.inventory.stock;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

interface StockRepository extends JpaRepository<Stock, UUID> {

  /**
   * Always locks in the same order. Otherwise two orders could each hold a row that the other one
   * needs, and both would wait forever.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT s FROM Stock s WHERE s.productId IN :productIds ORDER BY s.productId")
  List<Stock> lockAll(Set<UUID> productIds);

  @Modifying
  @NativeQuery(
      "INSERT INTO stock (product_id, on_hand, reserved) VALUES (:productId, 0, 0)"
          + " ON CONFLICT DO NOTHING")
  void createIfMissing(UUID productId);
}
