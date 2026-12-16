package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.cart.CartErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class ProductNotFoundException extends ApiException {

  ProductNotFoundException() {
    super(CartErrorCode.PRODUCT_NOT_FOUND, "The product does not exist or is not for sale");
  }
}
