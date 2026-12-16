package io.github.divyesh5981.support.error;

/**
 * A failure the client can understand. The message is sent to the client, so keep it safe to show.
 */
public abstract class ApiException extends RuntimeException {

  private final ErrorCode code;

  protected ApiException(ErrorCode code, String message) {
    this(code, message, null);
  }

  protected ApiException(ErrorCode code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  ErrorCode code() {
    return code;
  }
}
