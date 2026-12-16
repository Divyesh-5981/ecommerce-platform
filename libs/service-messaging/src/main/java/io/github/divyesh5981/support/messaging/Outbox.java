package io.github.divyesh5981.support.messaging;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Saves messages together with the data they are about. {@link OutboxSender} sends them later. */
public class Outbox {

  private final JdbcClient jdbc;
  private final JsonMapper json;

  Outbox(JdbcClient jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  /** Fails without a transaction, because the message and the data must be saved together. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void add(String topic, UUID key, Object message) {
    jdbc.sql(
            """
            INSERT INTO outbox (message_id, topic, message_key, message_type, body)
            VALUES (?, ?, ?, ?, ?)
            """)
        .params(
            UUID.randomUUID(),
            topic,
            key.toString(),
            message.getClass().getSimpleName(),
            json.writeValueAsString(message))
        .update();
  }

  Optional<Instant> oldest() {
    return jdbc.sql("SELECT created_at FROM outbox ORDER BY position LIMIT 1")
        .query(OffsetDateTime.class)
        .optional()
        .map(OffsetDateTime::toInstant);
  }
}
