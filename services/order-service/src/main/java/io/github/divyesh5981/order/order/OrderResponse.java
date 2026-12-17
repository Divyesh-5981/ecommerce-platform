package io.github.divyesh5981.order.order;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * @param cancelReason null unless the order is cancelled
 * @param deliveryAddress null for orders from before we asked for one
 */
record OrderResponse(
    UUID id,
    OrderStatus status,
    @Nullable CancelReason cancelReason,
    List<Item> items,
    Amount total,
    @Nullable DeliveryAddress deliveryAddress,
    Instant createdAt) {

  record Item(UUID productId, String name, int quantity, Amount price, Amount total) {

    private static Item from(OrderItem item) {
      return new Item(
          item.productId(),
          item.productName(),
          item.quantity(),
          Amount.from(item.price()),
          Amount.from(item.total()));
    }
  }

  static OrderResponse from(CustomerOrder order) {
    return new OrderResponse(
        order.getId(),
        order.getStatus(),
        order.getCancelReason(),
        order.getItems().stream().map(Item::from).toList(),
        Amount.from(order.getTotal()),
        order.getDeliveryAddress(),
        order.getCreatedAt());
  }
}
