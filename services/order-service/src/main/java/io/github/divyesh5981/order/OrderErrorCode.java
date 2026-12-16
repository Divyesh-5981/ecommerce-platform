package io.github.divyesh5981.order;

import io.github.divyesh5981.support.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum OrderErrorCode implements ErrorCode {
  ORDER_NOT_FOUND(HttpStatus.NOT_FOUND),
  CART_EMPTY(HttpStatus.CONFLICT),
  PRODUCT_NOT_FOR_SALE(HttpStatus.CONFLICT),
  MIXED_CURRENCIES(HttpStatus.CONFLICT),
  PRICE_CHANGED(HttpStatus.CONFLICT),
  EMAIL_NOT_VERIFIED(HttpStatus.CONFLICT),
  IDEMPOTENCY_KEY_REUSED(HttpStatus.CONFLICT),
  CART_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
  CATALOG_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE);

  private final HttpStatus status;

  OrderErrorCode(HttpStatus status) {
    this.status = status;
  }

  @Override
  public HttpStatus status() {
    return status;
  }
}
