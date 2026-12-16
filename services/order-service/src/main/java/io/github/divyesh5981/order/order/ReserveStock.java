package io.github.divyesh5981.order.order;

import java.util.List;
import java.util.UUID;

record ReserveStock(UUID orderId, List<Item> items) {

  record Item(UUID productId, int quantity) {}

  static ReserveStock forOrder(CustomerOrder order) {
    return new ReserveStock(
        order.getId(),
        order.getItems().stream()
            .map(item -> new Item(item.productId(), item.quantity()))
            .toList());
  }
}
