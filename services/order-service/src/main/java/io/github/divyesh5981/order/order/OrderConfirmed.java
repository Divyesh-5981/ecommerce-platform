package io.github.divyesh5981.order.order;

import java.util.List;
import java.util.UUID;

/** Tells everyone who cares. It carries what they need, so nobody has to ask us for details. */
record OrderConfirmed(
    UUID orderId, String customerId, String contactEmail, List<Item> items, Amount total) {

  record Item(UUID productId, String name, int quantity, Amount total) {}

  static OrderConfirmed from(CustomerOrder order) {
    return new OrderConfirmed(
        order.getId(),
        order.getCustomerId(),
        order.getContactEmail(),
        order.getItems().stream()
            .map(item ->
                new Item(
                    item.productId(),
                    item.productName(),
                    item.quantity(),
                    Amount.from(item.total())))
            .toList(),
        Amount.from(order.getTotal()));
  }
}
