package io.github.divyesh5981.support.messaging;

import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.Lifecycle;
import org.springframework.context.SmartLifecycle;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Creates the topics first and listens second. A listener that starts before its topic exists looks
 * for it again only minutes later. If Kafka is down when the service starts, this tries again.
 */
class KafkaStart implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(KafkaStart.class);

  private final KafkaAdmin admin;
  private final KafkaListenerEndpointRegistry listeners;
  private volatile boolean running;
  private volatile boolean done;

  KafkaStart(KafkaAdmin admin, KafkaListenerEndpointRegistry listeners) {
    this.admin = admin;
    this.listeners = listeners;
  }

  @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.SECONDS)
  void createTopicsAndListen() {
    if (running && !done && topicsExist()) {
      // Not listeners.start(): after a stop it skips listeners that do not start by themselves.
      listeners.getListenerContainers().forEach(Lifecycle::start);
      done = true;
      log.info("Kafka is ready");
    }
  }

  private boolean topicsExist() {
    try {
      return admin.initialize();
    } catch (IllegalStateException | KafkaException exception) {
      log.warn(
          "Kafka is not ready, will try again: {}",
          NestedExceptionUtils.getMostSpecificCause(exception).getMessage());
      return false;
    }
  }

  boolean isDone() {
    return done;
  }

  @Override
  public void start() {
    running = true;
  }

  /** Spring stops the listeners too. After the next start they must be started again. */
  @Override
  public void stop() {
    running = false;
    done = false;
  }

  @Override
  public boolean isRunning() {
    return running;
  }
}
