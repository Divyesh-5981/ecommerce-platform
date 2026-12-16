package io.github.divyesh5981.order.order;

import java.time.Instant;
import java.util.UUID;

record OrderSummary(UUID id, OrderStatus status, Amount total, Instant createdAt) {

  static OrderSummary from(CustomerOrder order) {
    return new OrderSummary(
        order.getId(), order.getStatus(), Amount.from(order.getTotal()), order.getCreatedAt());
  }
}
