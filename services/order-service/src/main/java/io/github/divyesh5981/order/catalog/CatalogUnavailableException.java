package io.github.divyesh5981.order.catalog;

import io.github.divyesh5981.order.OrderErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class CatalogUnavailableException extends ApiException {

  CatalogUnavailableException(Throwable cause) {
    super(
        OrderErrorCode.CATALOG_UNAVAILABLE,
        "Prices are unavailable right now. Try again soon with the same Idempotency-Key",
        cause);
  }
}
