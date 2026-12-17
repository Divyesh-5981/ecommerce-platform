package io.github.divyesh5981.support.test;

import static java.nio.charset.StandardCharsets.UTF_8;

import au.com.dius.pact.consumer.dsl.DslPart;
import au.com.dius.pact.consumer.dsl.LambdaDsl;
import au.com.dius.pact.consumer.dsl.LambdaDslJsonBody;
import au.com.dius.pact.consumer.dsl.LambdaDslObject;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.provider.MessageAndMetadata;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;

/** Carries messages between a contract and the real Kafka. */
public final class MessageContract {

  private static final String TYPE = "message-type";
  private static final String EXAMPLE_ORDER = "00000000-0000-0000-0000-0000000000aa";
  private static final String CURRENCY = "[A-Z]{3}";

  private MessageContract() {}

  /** Our listeners choose the work by this header, so it is part of every contract. */
  public static Map<String, Object> ofType(String type) {
    return Map.of(TYPE, type);
  }

  /** Every message between our services names the order it is about. */
  public static DslPart aboutAnOrder(Consumer<LambdaDslJsonBody> more) {
    return LambdaDsl.newJsonBody(
            body -> {
              body.uuid("orderId", UUID.fromString(EXAMPLE_ORDER));
              more.accept(body);
            })
        .build();
  }

  public static DslPart aboutAnOrder() {
    return aboutAnOrder(body -> {});
  }

  public static void money(LambdaDslObject amount) {
    amount.numberType("amount", 49.5).stringMatcher("currency", CURRENCY, "USD");
  }

  /** Sends the example from the contract, but about an order that exists in this test. */
  public static void send(
      KafkaProbe kafka, String topic, UUID order, List<AsynchronousMessage> contract) {
    AsynchronousMessage example = contract.getFirst();
    String type = example.getContents().getMetadata().get(TYPE).toString();
    String body = example.contentsAsString().replace(EXAMPLE_ORDER, order.toString());
    kafka.send(topic, order, UUID.randomUUID(), type, body);
  }

  /** What really arrived in Kafka, in the form that Pact compares with the contract. */
  public static MessageAndMetadata asSent(ConsumerRecord<String, String> message) {
    return new MessageAndMetadata(
        message.value().getBytes(UTF_8), Map.of(TYPE, KafkaProbe.typeOf(message)));
  }
}
