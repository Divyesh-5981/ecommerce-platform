package io.github.divyesh5981.support.messaging;

import java.util.Objects;
import java.util.stream.Stream;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration
@EnableConfigurationProperties(MessagingProperties.class)
@EnableScheduling
public class MessagingAutoConfiguration {

  private static final int RETRIES = 3;
  private static final int SEND_TIMEOUT_SECONDS = 30;
  private static final int ANY_PARTITION = -1;

  @Bean
  Outbox outbox(JdbcClient jdbc, JsonMapper json) {
    return new Outbox(jdbc, json);
  }

  @Bean
  Inbox inbox(JdbcClient jdbc, JsonMapper json) {
    return new Inbox(jdbc, json);
  }

  @Bean
  KafkaStart kafkaStart(KafkaAdmin admin, KafkaListenerEndpointRegistry listeners) {
    return new KafkaStart(admin, listeners);
  }

  @Bean
  OutboxSender outboxSender(
      JdbcClient jdbc,
      KafkaTemplate<String, String> kafka,
      KafkaStart start,
      PlatformTransactionManager transactions) {
    var transaction = new TransactionTemplate(transactions);
    transaction.setTimeout(SEND_TIMEOUT_SECONDS);
    return new OutboxSender(jdbc, kafka, start, transaction);
  }

  /** One broken message must not stop all others. But if our database is down, all would fail. */
  @Bean
  DefaultErrorHandler retryThenSetAside(
      KafkaTemplate<String, String> kafka, MessagingProperties messaging) {
    var setAside =
        new DeadLetterPublishingRecoverer(
            kafka,
            (message, exception) ->
                new TopicPartition(message.topic() + Topics.DEAD_LETTERS, ANY_PARTITION));
    long delay = messaging.retryDelay().toMillis();
    var handler = new DefaultErrorHandler(setAside, new FixedBackOff(delay, RETRIES));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    var untilItWorks = new FixedBackOff(delay, FixedBackOff.UNLIMITED_ATTEMPTS);
    handler.setBackOffFunction(
        (message, exception) -> isDatabaseOutage(exception) ? untilItWorks : null);
    return handler;
  }

  private static boolean isDatabaseOutage(Throwable exception) {
    return Stream.iterate(exception, Objects::nonNull, Throwable::getCause)
        .anyMatch(cause ->
            cause instanceof CannotCreateTransactionException
                || cause instanceof DataAccessResourceFailureException
                || cause instanceof TransientDataAccessException);
  }
}
