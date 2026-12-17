package io.github.divyesh5981.gateway.limit;

import io.github.divyesh5981.gateway.GatewayErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class TooManyRequestsException extends ApiException {

  TooManyRequestsException(long seconds) {
    super(
        GatewayErrorCode.TOO_MANY_REQUESTS,
        "Too many requests. Try again in " + seconds + (seconds == 1 ? " second" : " seconds"));
  }
}
