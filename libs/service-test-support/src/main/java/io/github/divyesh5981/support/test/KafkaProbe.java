package io.github.divyesh5981.support.test;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

/** Plays the other service: sends messages and looks at what ended up in a topic. */
public final class KafkaProbe implements AutoCloseable {

  private static final Duration PATIENCE = Duration.ofSeconds(20);

  private final String servers;
  private final KafkaProducer<String, String> producer;

  KafkaProbe(String servers) {
    this.servers = servers;
    this.producer =
        new KafkaProducer<>(
            Map.of("bootstrap.servers", servers), new StringSerializer(), new StringSerializer());
  }

  public void send(String topic, UUID key, UUID messageId, String type, String body) {
    send(topic, key, messageId, type, body, Map.of());
  }

  public void send(
      String topic,
      UUID key,
      UUID messageId,
      String type,
      String body,
      Map<String, String> moreHeaders) {
    var message = new ProducerRecord<>(topic, key.toString(), body);
    message.headers().add("message-id", messageId.toString().getBytes(UTF_8));
    message.headers().add("message-type", type.getBytes(UTF_8));
    moreHeaders.forEach((name, value) -> message.headers().add(name, value.getBytes(UTF_8)));
    producer.send(message);
    producer.flush();
  }

  /** Waits until the topic holds this many messages with the key, then returns them in order. */
  public List<ConsumerRecord<String, String>> waitFor(String topic, UUID key, int count) {
    Instant giveUp = Instant.now().plus(PATIENCE);
    List<ConsumerRecord<String, String>> found = new ArrayList<>();
    Map<String, Object> settings =
        Map.of("bootstrap.servers", servers, "auto.offset.reset", "earliest");
    try (var consumer =
        new KafkaConsumer<>(settings, new StringDeserializer(), new StringDeserializer())) {
      List<TopicPartition> partitions =
          consumer.partitionsFor(topic, PATIENCE).stream()
              .map(partition -> new TopicPartition(topic, partition.partition()))
              .toList();
      consumer.assign(partitions);
      consumer.seekToBeginning(partitions);
      while (found.size() < count && Instant.now().isBefore(giveUp)) {
        for (var message : consumer.poll(Duration.ofMillis(200))) {
          if (key.toString().equals(message.key())) {
            found.add(message);
          }
        }
      }
    }
    if (found.size() < count) {
      throw new AssertionError(
          "Expected " + count + " messages for " + key + " in " + topic + ", found " + found);
    }
    return found;
  }

  /** Every value, because a header can be there twice by mistake. */
  public static List<String> headers(ConsumerRecord<String, String> message, String name) {
    List<String> values = new ArrayList<>();
    message
        .headers()
        .headers(name)
        .forEach(header -> values.add(new String(header.value(), UTF_8)));
    return values;
  }

  public static String typeOf(ConsumerRecord<String, String> message) {
    return new String(message.headers().lastHeader("message-type").value(), UTF_8);
  }

  @Override
  public void close() {
    producer.close();
  }
}
