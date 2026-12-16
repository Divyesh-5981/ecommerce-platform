package io.github.divyesh5981.support.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Handles each message once, although Kafka may deliver it more often. */
public class Inbox {

  private static final Logger log = LoggerFactory.getLogger(Inbox.class);

  // Longer than the seven days Kafka keeps a message, so a repeat always finds its id here.
  private static final int DAYS_TO_REMEMBER = 14;

  private final JdbcClient jdbc;
  private final JsonMapper json;

  Inbox(JdbcClient jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  /** The id and the work are saved in one transaction: both or none. */
  @Transactional
  public void handleOnce(ConsumerRecord<String, String> message, MessageHandlers handlers) {
    String type = header(message, MessageHeaders.TYPE);
    if (!handlers.know(type)) {
      log.debug("Ignoring a {}, because nothing here handles it", type);
      return;
    }
    UUID id = id(message);
    if (isRepeat(id)) {
      log.info("Ignoring {} {}, because it was handled before", type, id);
      return;
    }
    handlers.handle(type, message.value(), json);
  }

  @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
  void forgetOldMessages() {
    jdbc.sql("DELETE FROM inbox WHERE handled_at < now() - make_interval(days => ?)")
        .param(DAYS_TO_REMEMBER)
        .update();
  }

  private boolean isRepeat(UUID id) {
    return jdbc.sql("INSERT INTO inbox (message_id) VALUES (?) ON CONFLICT DO NOTHING")
            .param(id)
            .update()
        == 0;
  }

  private static UUID id(ConsumerRecord<String, String> message) {
    String id = header(message, MessageHeaders.ID);
    try {
      return UUID.fromString(id);
    } catch (IllegalArgumentException exception) {
      throw new MalformedMessageException("The message id is not a UUID: " + id, exception);
    }
  }

  private static String header(ConsumerRecord<String, String> message, String name) {
    Header header = message.headers().lastHeader(name);
    if (header == null) {
      throw new MalformedMessageException("The header " + name + " is missing");
    }
    return new String(header.value(), UTF_8);
  }
}
