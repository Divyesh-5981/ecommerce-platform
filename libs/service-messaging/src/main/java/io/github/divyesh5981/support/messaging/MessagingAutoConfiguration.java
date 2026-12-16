package io.github.divyesh5981.support.messaging;

import io.github.divyesh5981.support.error.OutageDetector;
import java.util.List;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration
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

  /**
   * One broken message must not stop all others. But if a system we need is down, all would fail.
   */
  @Bean
  DefaultErrorHandler retryThenSetAside(
      KafkaTemplate<String, String> kafka,
      MessagingProperties messaging,
      List<OutageDetector> outageDetectors) {
    var setAside =
        new DeadLetterPublishingRecoverer(
            kafka,
            (message, exception) ->
                new TopicPartition(message.topic() + Topics.DEAD_LETTERS, ANY_PARTITION));
    long delay = messaging.retryDelay().toMillis();
    var handler = new DefaultErrorHandler(setAside, new FixedBackOff(delay, RETRIES));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    var untilItWorks = new FixedBackOff(delay, FixedBackOff.UNLIMITED_ATTEMPTS);
    handler.setBackOffFunction((message, exception) ->
        outageDetectors.stream().anyMatch(detector -> detector.isOutage(exception))
            ? untilItWorks
            : null);
    return handler;
  }
}
