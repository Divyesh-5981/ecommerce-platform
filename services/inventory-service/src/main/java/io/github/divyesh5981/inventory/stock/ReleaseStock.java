package io.github.divyesh5981.inventory.stock;

import java.util.Objects;
import java.util.UUID;

/** Sent by Order when an order with reserved stock is cancelled. */
record ReleaseStock(UUID orderId) {

  ReleaseStock {
    Objects.requireNonNull(orderId, "orderId");
  }
}
