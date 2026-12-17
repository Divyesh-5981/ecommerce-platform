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
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "orders")
class CustomerOrder {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private String customerId;
  private String idempotencyKey;
  private String contactEmail;
  private String paymentMethod;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  @Enumerated(EnumType.STRING)
  private CancelReason cancelReason;

  @Embedded private @Nullable DeliveryAddress deliveryAddress;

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

  CustomerOrder(Checkout checkout, PricedCart cart) {
    this.customerId = checkout.customer().value();
    this.idempotencyKey = checkout.idempotencyKey();
    this.contactEmail = checkout.contactEmail();
    this.paymentMethod = checkout.paymentMethod();
    this.deliveryAddress = checkout.deliveryAddress();
    this.status = OrderStatus.PENDING;
    this.items.addAll(cart.items());
    this.total = cart.total();
  }

  /** A repeated request must not quietly change what the customer agreed to the first time. */
  boolean cameFrom(Checkout checkout) {
    return Amount.from(total).isSameAs(checkout.expectedTotal())
        && paymentMethod.equals(checkout.paymentMethod())
        && Objects.equals(deliveryAddress, checkout.deliveryAddress());
  }

  void stockReserved() {
    move(OrderStatus.PENDING, OrderStatus.STOCK_RESERVED);
  }

  void stockRejected() {
    move(OrderStatus.PENDING, OrderStatus.CANCELLED);
    cancelReason = CancelReason.OUT_OF_STOCK;
  }

  void paymentSucceeded() {
    move(OrderStatus.STOCK_RESERVED, OrderStatus.CONFIRMED);
  }

  /** Not cancelled yet, because the order still holds stock. */
  void paymentRefused() {
    move(OrderStatus.STOCK_RESERVED, OrderStatus.CANCELLING);
    cancelReason = CancelReason.PAYMENT_REFUSED;
  }

  void stockReleased() {
    move(OrderStatus.CANCELLING, OrderStatus.CANCELLED);
  }

  private void move(OrderStatus from, OrderStatus to) {
    if (status != from) {
      throw new IllegalStateException(
          "Order " + id + " cannot become " + to + ", because it is " + status);
    }
    status = to;
  }

  UUID getId() {
    return id;
  }

  String getCustomerId() {
    return customerId;
  }

  String getContactEmail() {
    return contactEmail;
  }

  String getPaymentMethod() {
    return paymentMethod;
  }

  @Nullable DeliveryAddress getDeliveryAddress() {
    return deliveryAddress;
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
