package io.github.divyesh5981.payment.provider;

/** The money may be taken or not. Only the same request with the same key can tell. */
public class NoClearAnswerException extends RuntimeException {

  NoClearAnswerException(Throwable cause) {
    super(cause.getMessage(), cause);
  }

  NoClearAnswerException(String message) {
    super(message);
  }
}
