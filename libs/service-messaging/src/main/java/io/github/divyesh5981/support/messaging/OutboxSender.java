package io.github.divyesh5981.support.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import io.github.divyesh5981.support.tracing.Traces;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends one message after the other and stops at the first failure, so messages about the same
 * thing never overtake each other. After a crash some messages are sent twice, but none is lost.
 */
class OutboxSender {

  private static final Logger log = LoggerFactory.getLogger(OutboxSender.class);
  private static final int BATCH_SIZE = 100;

  // Any number works, as long as every copy of the service uses the same one.
  static final long ONE_SENDER_AT_A_TIME = 7_041_001L;

  private final JdbcClient jdbc;
  private final KafkaTemplate<String, String> kafka;
  private final KafkaStart start;
  private final TransactionTemplate transaction;

  OutboxSender(
      JdbcClient jdbc,
      KafkaTemplate<String, String> kafka,
      KafkaStart start,
      TransactionTemplate transaction) {
    this.jdbc = jdbc;
    this.kafka = kafka;
    this.start = start;
    this.transaction = transaction;
  }

  @Scheduled(fixedDelayString = "${messaging.send-interval}")
  void sendWaitingMessages() {
    if (!start.isDone()) {
      return;
    }
    try {
      while (transaction.execute(status -> sendBatch())) {
        log.debug("More messages are waiting");
      }
    } catch (DataAccessException | TransactionException exception) {
      log.warn("Cannot read the outbox now, will try again: {}", exception.getMessage());
    }
  }

  private boolean sendBatch() {
    if (!jdbc.sql("SELECT pg_try_advisory_xact_lock(?)")
        .param(ONE_SENDER_AT_A_TIME)
        .query(Boolean.class)
        .single()) {
      return false;
    }
    List<Message> messages =
        jdbc.sql("SELECT * FROM outbox ORDER BY position LIMIT ?")
            .param(BATCH_SIZE)
            .query(Message.class)
            .list();
    for (Message message : messages) {
      if (!send(message)) {
        return false;
      }
      jdbc.sql("DELETE FROM outbox WHERE position = ?").param(message.position()).update();
    }
    return messages.size() == BATCH_SIZE;
  }

  private boolean send(Message message) {
    var data = new ProducerRecord<>(message.topic(), message.messageKey(), message.body());
    data.headers().add(MessageHeaders.ID, message.messageId().toString().getBytes(UTF_8));
    data.headers().add(MessageHeaders.TYPE, message.messageType().getBytes(UTF_8));
    if (message.traceparent() != null) {
      data.headers().add(Traces.HEADER, message.traceparent().getBytes(UTF_8));
    }
    try {
      kafka.send(data).get();
      return true;
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return false;
    } catch (ExecutionException | KafkaException exception) {
      log.warn("Kafka did not take a message, will try again: {}", exception.getMessage());
      return false;
    }
  }

  record Message(
      long position,
      UUID messageId,
      String topic,
      String messageKey,
      String messageType,
      String body,
      @Nullable String traceparent) {}
}
