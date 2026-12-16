package io.github.divyesh5981.order.order;

import java.util.UUID;

record TakePayment(UUID orderId, Amount total, String paymentMethod) {

  static TakePayment forOrder(CustomerOrder order) {
    return new TakePayment(order.getId(), Amount.from(order.getTotal()), order.getPaymentMethod());
  }
}
