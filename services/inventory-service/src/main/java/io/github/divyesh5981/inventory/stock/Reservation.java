package io.github.divyesh5981.inventory.stock;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
class Reservation {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID orderId;
  private UUID productId;
  private int quantity;
  @CreationTimestamp private Instant createdAt;

  protected Reservation() {}

  Reservation(UUID orderId, UUID productId, int quantity) {
    this.orderId = orderId;
    this.productId = productId;
    this.quantity = quantity;
  }

  UUID getProductId() {
    return productId;
  }

  int getQuantity() {
    return quantity;
  }
}
