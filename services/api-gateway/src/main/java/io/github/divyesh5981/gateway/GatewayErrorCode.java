package io.github.divyesh5981.gateway;

import io.github.divyesh5981.support.error.ErrorCode;
import org.springframework.http.HttpStatus;

public enum GatewayErrorCode implements ErrorCode {
  TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS);

  private final HttpStatus status;

  GatewayErrorCode(HttpStatus status) {
    this.status = status;
  }

  @Override
  public HttpStatus status() {
    return status;
  }
}
