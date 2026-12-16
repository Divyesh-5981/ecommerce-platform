package io.github.divyesh5981.support.messaging;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

/** Handles each message once, although Kafka may deliver it more often. */
public class Inbox {

  private static final Logger log = LoggerFactory.getLogger(Inbox.class);

  // Longer than the seven days Kafka keeps a message, so a repeat always finds its id here.
  private static final int DAYS_TO_REMEMBER = 14;

  private final JdbcClient jdbc;
  private final MessageDispatcher dispatcher;

  Inbox(JdbcClient jdbc, MessageDispatcher dispatcher) {
    this.jdbc = jdbc;
    this.dispatcher = dispatcher;
  }

  /** The id and the work are saved in one transaction: both or none. */
  @Transactional
  public void handleOnce(ConsumerRecord<String, String> message, MessageHandlers handlers) {
    if (handlers.know(MessageHeaders.typeOf(message)) && isRepeat(MessageHeaders.idOf(message))) {
      log.info("Ignoring message {}, because it was handled before", MessageHeaders.idOf(message));
      return;
    }
    dispatcher.dispatch(message, handlers);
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
}
