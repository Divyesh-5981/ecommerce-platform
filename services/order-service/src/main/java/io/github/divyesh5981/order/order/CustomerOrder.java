package io.github.divyesh5981.order.order;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "orders")
class CustomerOrder {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private String customerId;
  private String idempotencyKey;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  @Enumerated(EnumType.STRING)
  private CancelReason cancelReason;

  @Embedded
  @AttributeOverride(name = "amount", column = @Column(name = "total_amount"))
  @AttributeOverride(name = "currency", column = @Column(name = "total_currency"))
  private Money total;

  @ElementCollection
  @CollectionTable(name = "order_item", joinColumns = @JoinColumn(name = "order_id"))
  @OrderBy("productId")
  private List<OrderItem> items = new ArrayList<>();

  @Version private long version;
  @CreationTimestamp private Instant createdAt;
  @UpdateTimestamp private Instant updatedAt;

  protected CustomerOrder() {}

  CustomerOrder(String customerId, String idempotencyKey, PricedCart cart) {
    this.customerId = customerId;
    this.idempotencyKey = idempotencyKey;
    this.status = OrderStatus.PENDING;
    this.items.addAll(cart.items());
    this.total = cart.total();
  }

  void stockReserved() {
    requirePending();
    status = OrderStatus.STOCK_RESERVED;
  }

  void cancel(CancelReason reason) {
    requirePending();
    status = OrderStatus.CANCELLED;
    cancelReason = reason;
  }

  private void requirePending() {
    if (status != OrderStatus.PENDING) {
      throw new IllegalStateException("Order " + id + " is already " + status);
    }
  }

  UUID getId() {
    return id;
  }

  OrderStatus getStatus() {
    return status;
  }

  CancelReason getCancelReason() {
    return cancelReason;
  }

  Money getTotal() {
    return total;
  }

  List<OrderItem> getItems() {
    return List.copyOf(items);
  }

  Instant getCreatedAt() {
    return createdAt;
  }
}
