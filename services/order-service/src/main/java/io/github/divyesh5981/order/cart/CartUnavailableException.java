package io.github.divyesh5981.order.cart;

import io.github.divyesh5981.order.OrderErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class CartUnavailableException extends ApiException {

  CartUnavailableException(Throwable cause) {
    super(
        OrderErrorCode.CART_UNAVAILABLE,
        "Your cart is unavailable right now. Try again soon with the same Idempotency-Key",
        cause);
  }
}
