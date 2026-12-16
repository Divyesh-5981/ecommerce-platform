package io.github.divyesh5981.support.messaging;

import io.github.divyesh5981.support.error.OutageDetector;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.LoggingProducerListener;
import org.springframework.kafka.support.ProducerListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration(before = KafkaAutoConfiguration.class)
@EnableConfigurationProperties(MessagingProperties.class)
@EnableScheduling
public class MessagingAutoConfiguration {

  private static final int RETRIES = 3;
  private static final int ANY_PARTITION = -1;

  @Bean
  MessageDispatcher messageDispatcher(JsonMapper json) {
    return new MessageDispatcher(json);
  }

  @Bean
  KafkaStart kafkaStart(KafkaAdmin admin, KafkaListenerEndpointRegistry listeners) {
    return new KafkaStart(admin, listeners);
  }

  /** By default, the log shows the message when sending fails. Ours can hold an email address. */
  @Bean
  ProducerListener<Object, Object> failedSendsWithoutTheirContent() {
    var log = new LoggingProducerListener<>();
    log.setIncludeContents(false);
    return log;
  }

  /**
   * One broken message must not stop all others. But if a system we need is down, all would fail.
   */
  @Bean
  DefaultErrorHandler retryThenSetAside(
      KafkaTemplate<String, String> kafka,
      MessagingProperties messaging,
      List<OutageDetector> outageDetectors,
      MeterRegistry metrics) {
    var setAside =
        new DeadLetterPublishingRecoverer(
            kafka,
            (message, exception) ->
                new TopicPartition(message.topic() + Topics.DEAD_LETTERS, ANY_PARTITION));
    Counter setAsideCount =
        Counter.builder("messages.set.aside")
            .description("Messages that nobody could handle, now in a dead letter topic")
            .register(metrics);
    long delay = messaging.retryDelay().toMillis();
    var handler =
        new DefaultErrorHandler(
            (message, exception) -> {
              setAside.accept(message, exception);
              setAsideCount.increment();
            },
            new FixedBackOff(delay, RETRIES));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    var untilItWorks = new FixedBackOff(delay, FixedBackOff.UNLIMITED_ATTEMPTS);
    handler.setBackOffFunction((message, exception) ->
        outageDetectors.stream().anyMatch(detector -> detector.isOutage(exception))
            ? untilItWorks
            : null);
    return handler;
  }
}
