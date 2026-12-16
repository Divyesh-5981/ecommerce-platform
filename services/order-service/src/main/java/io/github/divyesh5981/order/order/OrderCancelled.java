package io.github.divyesh5981.order.order;

import java.util.UUID;

record OrderCancelled(UUID orderId, String customerId, String contactEmail, CancelReason reason) {

  static OrderCancelled from(CustomerOrder order) {
    return new OrderCancelled(
        order.getId(), order.getCustomerId(), order.getContactEmail(), order.getCancelReason());
  }
}
