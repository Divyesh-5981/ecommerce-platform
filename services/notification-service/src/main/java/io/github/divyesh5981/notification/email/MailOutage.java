package io.github.divyesh5981.notification.email;

import io.github.divyesh5981.support.error.OutageDetector;
import jakarta.mail.SendFailedException;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;

/** If the server is away, every email fails. If it refuses one address, only that one does. */
@Component
class MailOutage implements OutageDetector {

  @Override
  public boolean isOutage(Exception exception) {
    return Stream.iterate((Throwable) exception, Objects::nonNull, Throwable::getCause)
        .anyMatch(MailOutage::concernsEveryEmail);
  }

  private static boolean concernsEveryEmail(Throwable exception) {
    return exception instanceof MailAuthenticationException
        || exception instanceof MailSendException failure && !refusesTheAddress(failure);
  }

  private static boolean refusesTheAddress(MailSendException failure) {
    return Arrays.stream(failure.getMessageExceptions())
        .anyMatch(SendFailedException.class::isInstance);
  }
}
