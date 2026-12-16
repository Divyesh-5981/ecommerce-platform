package io.github.divyesh5981.inventory.stock;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Sent by Order. A quantity below one would give stock back, so it must never get past here. */
record ReserveStock(UUID orderId, List<Item> items) {

  ReserveStock {
    Objects.requireNonNull(orderId, "orderId");
    if (items == null || items.isEmpty()) {
      throw new IllegalArgumentException("There is nothing to reserve");
    }
  }

  record Item(UUID productId, int quantity) {

    Item {
      Objects.requireNonNull(productId, "productId");
      if (quantity < 1) {
        throw new IllegalArgumentException("The quantity must be at least 1, not " + quantity);
      }
    }
  }
}
