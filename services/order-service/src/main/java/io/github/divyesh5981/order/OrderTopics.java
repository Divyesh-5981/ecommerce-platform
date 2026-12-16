package io.github.divyesh5981.order;

import io.github.divyesh5981.support.messaging.Topics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

/** Inventory creates the same topics. Whichever service starts first does it. */
@Configuration(proxyBeanMethods = false)
public class OrderTopics {

  public static final String INVENTORY_COMMANDS = "inventory.commands";
  public static final String INVENTORY_EVENTS = "inventory.events";

  @Bean
  NewTopics inventoryCommands() {
    return Topics.withDeadLetters(INVENTORY_COMMANDS);
  }

  @Bean
  NewTopics inventoryEvents() {
    return Topics.withDeadLetters(INVENTORY_EVENTS);
  }
}
