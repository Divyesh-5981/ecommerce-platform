package io.github.divyesh5981.catalog.error;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
  VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
  UNKNOWN_CATEGORY(HttpStatus.BAD_REQUEST),
  PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND),
  DUPLICATE_SKU(HttpStatus.CONFLICT),
  CONCURRENT_UPDATE(HttpStatus.CONFLICT),
  TEMPORARILY_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE),
  INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

  private final HttpStatus status;

  ErrorCode(HttpStatus status) {
    this.status = status;
  }

  HttpStatus status() {
    return status;
  }
}
