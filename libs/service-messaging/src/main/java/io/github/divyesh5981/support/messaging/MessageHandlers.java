package io.github.divyesh5981.support.messaging;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Connects each type of message to the code that handles it. */
public final class MessageHandlers {

  private final Map<String, Handler<?>> handlers = new HashMap<>();

  public <T> MessageHandlers on(Class<T> type, Consumer<T> work) {
    handlers.put(type.getSimpleName(), new Handler<>(type, work));
    return this;
  }

  boolean know(String type) {
    return handlers.containsKey(type);
  }

  void handle(String type, String body, JsonMapper json) {
    handlers.get(type).handle(body, json);
  }

  private record Handler<T>(Class<T> type, Consumer<T> work) {

    void handle(String body, JsonMapper json) {
      work.accept(read(body, json));
    }

    private T read(String body, JsonMapper json) {
      try {
        return json.readValue(body, type);
      } catch (JacksonException exception) {
        throw new MalformedMessageException("Not a valid " + type.getSimpleName(), exception);
      }
    }
  }
}
