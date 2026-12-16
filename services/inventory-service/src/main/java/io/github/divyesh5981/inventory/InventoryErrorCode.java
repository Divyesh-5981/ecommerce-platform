package io.github.divyesh5981.inventory;

import io.github.divyesh5981.support.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum InventoryErrorCode implements ErrorCode {
  STOCK_NOT_FOUND(HttpStatus.NOT_FOUND),
  STOCK_BELOW_RESERVED(HttpStatus.CONFLICT);

  private final HttpStatus status;

  InventoryErrorCode(HttpStatus status) {
    this.status = status;
  }

  @Override
  public HttpStatus status() {
    return status;
  }
}
