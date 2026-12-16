package io.github.divyesh5981.support.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

/**
 * Hands a message to the code for its type. It does not recognise repeats, so the work must be safe
 * to repeat by itself. A service with a database uses {@link Inbox} instead.
 */
public class MessageDispatcher {

  private static final Logger log = LoggerFactory.getLogger(MessageDispatcher.class);

  private final JsonMapper json;

  MessageDispatcher(JsonMapper json) {
    this.json = json;
  }

  public void dispatch(ConsumerRecord<String, String> message, MessageHandlers handlers) {
    String type = MessageHeaders.typeOf(message);
    if (handlers.know(type)) {
      handlers.handle(type, message.value(), json);
    } else {
      log.debug("Ignoring a {}, because nothing here handles it", type);
    }
  }
}
