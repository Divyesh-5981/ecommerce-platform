package io.github.divyesh5981.order;

import io.github.divyesh5981.support.messaging.Topics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

/** The other services create some of the same topics. Whichever service starts first does it. */
@Configuration(proxyBeanMethods = false)
public class OrderTopics {

  public static final String INVENTORY_COMMANDS = "inventory.commands";
  public static final String INVENTORY_EVENTS = "inventory.events";
  public static final String PAYMENT_COMMANDS = "payment.commands";
  public static final String PAYMENT_EVENTS = "payment.events";
  public static final String ORDER_EVENTS = "order.events";

  @Bean
  NewTopics inventoryCommands() {
    return Topics.withDeadLetters(INVENTORY_COMMANDS);
  }

  @Bean
  NewTopics inventoryEvents() {
    return Topics.withDeadLetters(INVENTORY_EVENTS);
  }

  @Bean
  NewTopics paymentCommands() {
    return Topics.withDeadLetters(PAYMENT_COMMANDS);
  }

  @Bean
  NewTopics paymentEvents() {
    return Topics.withDeadLetters(PAYMENT_EVENTS);
  }

  @Bean
  NewTopics orderEvents() {
    return Topics.withDeadLetters(ORDER_EVENTS);
  }
}
