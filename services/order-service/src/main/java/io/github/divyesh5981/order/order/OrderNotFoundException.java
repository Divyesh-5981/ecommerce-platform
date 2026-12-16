package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.OrderErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class OrderNotFoundException extends ApiException {

  OrderNotFoundException() {
    super(OrderErrorCode.ORDER_NOT_FOUND, "You have no order with this id");
  }
}
