package io.github.divyesh5981.catalog;

import io.github.divyesh5981.support.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum CatalogErrorCode implements ErrorCode {
  UNKNOWN_CATEGORY(HttpStatus.BAD_REQUEST),
  PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND),
  DUPLICATE_SKU(HttpStatus.CONFLICT);

  private final HttpStatus status;

  CatalogErrorCode(HttpStatus status) {
    this.status = status;
  }

  @Override
  public HttpStatus status() {
    return status;
  }
}
