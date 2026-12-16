package io.github.divyesh5981.cart.catalog;

import io.github.divyesh5981.cart.CartErrorCode;
import io.github.divyesh5981.support.error.ApiException;

public class CatalogUnavailableException extends ApiException {

  CatalogUnavailableException(Throwable cause) {
    super(
        CartErrorCode.CATALOG_UNAVAILABLE,
        "Product information is unavailable right now. Try again soon",
        cause);
  }
}
