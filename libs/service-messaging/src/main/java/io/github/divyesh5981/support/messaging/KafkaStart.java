package io.github.divyesh5981.support.messaging;

import java.util.concurrent.TimeUnit;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Creates the topics first and listens second. A listener that starts before its topic exists looks
 * for it again only minutes later. If Kafka is down when the service starts, this tries again.
 */
class KafkaStart {

  private final KafkaAdmin admin;
  private final KafkaListenerEndpointRegistry listeners;
  private volatile boolean done;

  KafkaStart(KafkaAdmin admin, KafkaListenerEndpointRegistry listeners) {
    this.admin = admin;
    this.listeners = listeners;
  }

  @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
  void createTopicsAndListen() {
    if (!done && admin.initialize()) {
      listeners.start();
      done = true;
    }
  }

  boolean isDone() {
    return done;
  }
}
