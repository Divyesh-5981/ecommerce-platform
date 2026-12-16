package io.github.divyesh5981.support.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;

final class MessageHeaders {

  static final String ID = "message-id";
  static final String TYPE = "message-type";

  private MessageHeaders() {}

  static String typeOf(ConsumerRecord<String, String> message) {
    return read(message, TYPE);
  }

  static UUID idOf(ConsumerRecord<String, String> message) {
    String id = read(message, ID);
    try {
      return UUID.fromString(id);
    } catch (IllegalArgumentException exception) {
      throw new MalformedMessageException("The message id is not a UUID: " + id, exception);
    }
  }

  private static String read(ConsumerRecord<String, String> message, String name) {
    Header header = message.headers().lastHeader(name);
    if (header == null) {
      throw new MalformedMessageException("The header " + name + " is missing");
    }
    return new String(header.value(), UTF_8);
  }
}
