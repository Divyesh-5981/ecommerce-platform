package io.github.divyesh5981.notification;

import io.github.divyesh5981.support.messaging.Topics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

/** Order creates the same topic. Whichever service starts first does it. */
@Configuration(proxyBeanMethods = false)
public class NotificationTopics {

  public static final String ORDER_EVENTS = "order.events";

  @Bean
  NewTopics orderEvents() {
    return Topics.withDeadLetters(ORDER_EVENTS);
  }
}
