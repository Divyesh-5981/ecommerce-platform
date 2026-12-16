package io.github.divyesh5981.order.order;

/** Another request with the same key was faster. */
class KeyAlreadyUsedException extends RuntimeException {

  KeyAlreadyUsedException(Throwable cause) {
    super(cause);
  }
}
