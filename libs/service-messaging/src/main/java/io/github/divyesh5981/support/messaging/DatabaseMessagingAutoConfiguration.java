package io.github.divyesh5981.support.messaging;

import io.github.divyesh5981.support.metrics.OldestWaiting;
import io.github.divyesh5981.support.tracing.Traces;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.jdbc.autoconfigure.JdbcClientAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Outbox and inbox share a transaction with the data, so only a service with a database has them.
 */
@AutoConfiguration(after = {MessagingAutoConfiguration.class, JdbcClientAutoConfiguration.class})
@ConditionalOnBean(JdbcClient.class)
public class DatabaseMessagingAutoConfiguration {

  private static final int SEND_TIMEOUT_SECONDS = 30;

  @Bean
  Outbox outbox(JdbcClient jdbc, JsonMapper json, Traces traces) {
    return new Outbox(jdbc, json, traces);
  }

  @Bean
  MeterBinder outboxMetrics(Outbox outbox) {
    return OldestWaiting.gauge(
        "outbox.oldest.age", "How long a message has been waiting to be sent", outbox::oldest);
  }

  @Bean
  Inbox inbox(JdbcClient jdbc, MessageDispatcher dispatcher) {
    return new Inbox(jdbc, dispatcher);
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
}
