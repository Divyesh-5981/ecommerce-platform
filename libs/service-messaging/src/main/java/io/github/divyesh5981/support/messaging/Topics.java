package io.github.divyesh5981.support.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;

/** Creates a topic and the place for its messages that nobody can handle. */
public final class Topics {

  static final String DEAD_LETTERS = "-dlt";
  private static final int PARTITIONS = 3;

  private Topics() {}

  public static NewTopics withDeadLetters(String name) {
    NewTopic topic = TopicBuilder.name(name).partitions(PARTITIONS).build();
    NewTopic deadLetters = TopicBuilder.name(name + DEAD_LETTERS).partitions(1).build();
    return new NewTopics(topic, deadLetters);
  }
}
