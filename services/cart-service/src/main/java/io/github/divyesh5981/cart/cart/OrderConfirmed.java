package io.github.divyesh5981.cart.cart;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Sent by Order. A quantity below one would fill the cart, so it must never get past here. */
record OrderConfirmed(UUID orderId, String customerId, List<Item> items) {

  OrderConfirmed {
    Objects.requireNonNull(orderId, "orderId");
    Objects.requireNonNull(customerId, "customerId");
    Objects.requireNonNull(items, "items");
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
