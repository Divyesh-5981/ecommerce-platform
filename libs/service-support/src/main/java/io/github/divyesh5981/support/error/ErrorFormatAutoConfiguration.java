package io.github.divyesh5981.support.error;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/** Gives every service the same error format as soon as it has this library. */
@AutoConfiguration
@Import(ApiExceptionHandler.class)
public class ErrorFormatAutoConfiguration {

  @Bean
  OutageDetector databaseOutageDetector() {
    return new DatabaseOutageDetector();
  }
}
