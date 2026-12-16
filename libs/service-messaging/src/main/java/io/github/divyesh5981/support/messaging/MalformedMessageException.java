package io.github.divyesh5981.support.messaging;

/** Trying again cannot help, so the message goes straight to the dead letter topic. */
class MalformedMessageException extends RuntimeException {

  MalformedMessageException(String message) {
    super(message);
  }

  MalformedMessageException(String message, Throwable cause) {
    super(message, cause);
  }
}
