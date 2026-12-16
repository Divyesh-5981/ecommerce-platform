package io.github.divyesh5981.support.error;

import org.springframework.http.HttpStatus;

/** A stable name that clients can react to. Each service lists its own codes in an enum. */
public interface ErrorCode {

  String name();

  HttpStatus status();
}
