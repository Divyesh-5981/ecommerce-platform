package io.github.divyesh5981.support.error;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.transaction.CannotCreateTransactionException;

/** The database is down, too slow, or went away in the middle of our work. */
class DatabaseOutageDetector implements OutageDetector {

  private static final List<String> SIGNS =
      List.of(
          CannotCreateTransactionException.class.getName(),
          DataAccessResourceFailureException.class.getName(),
          TransientDataAccessException.class.getName(),
          // The connection broke, so even the rollback failed. It hides the error that came first.
          "org.hibernate.TransactionException");

  @Override
  public boolean isOutage(Exception exception) {
    return Stream.iterate((Throwable) exception, Objects::nonNull, Throwable::getCause)
        .flatMap(cause -> typesOf(cause.getClass()))
        .anyMatch(SIGNS::contains);
  }

  private static Stream<String> typesOf(Class<?> type) {
    return Stream.<Class<?>>iterate(type, Objects::nonNull, Class::getSuperclass)
        .map(Class::getName);
  }
}
