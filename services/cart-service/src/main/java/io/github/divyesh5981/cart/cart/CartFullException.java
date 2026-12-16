package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.cart.CartErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class CartFullException extends ApiException {

  CartFullException() {
    super(CartErrorCode.CART_FULL, "The cart cannot hold more different products");
  }
}
