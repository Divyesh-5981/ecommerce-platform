package io.github.divyesh5981.inventory;

import io.github.divyesh5981.support.messaging.Topics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

@Configuration(proxyBeanMethods = false)
public class InventoryTopics {

  public static final String COMMANDS = "inventory.commands";
  public static final String EVENTS = "inventory.events";

  @Bean
  NewTopics commands() {
    return Topics.withDeadLetters(COMMANDS);
  }

  @Bean
  NewTopics events() {
    return Topics.withDeadLetters(EVENTS);
  }
}
