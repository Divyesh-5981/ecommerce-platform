package io.github.divyesh5981.inventory.stock;

import static io.github.divyesh5981.support.test.KafkaProbe.typeOf;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Talks to Inventory the way Order does: a command goes in, an event comes out. */
@IntegrationTest
class ReserveStockIT {

  @Autowired private RestTestClient client;
  @Autowired private KafkaProbe kafka;

  private StockApi stock;

  @BeforeEach
  void openStockApi() {
    stock = new StockApi(client);
  }

  @Test
  void reservesEverythingInTheOrder() {
    UUID lamp = stock.newProduct(5);
    UUID chair = stock.newProduct(1);
    UUID order = UUID.randomUUID();

    send(order, UUID.randomUUID(), items(item(lamp, 2), item(chair, 1)));

    assertThat(typeOf(answerTo(order))).isEqualTo("StockReserved");
    stock.expectReserved(lamp, 2);
    stock.expectReserved(chair, 1);
  }

  @Test
  void reservesNothingIfOneProductIsShort() {
    UUID enough = stock.newProduct(5);
    UUID tooFew = stock.newProduct(1);
    UUID neverSeen = UUID.randomUUID();
    UUID order = UUID.randomUUID();

    send(order, UUID.randomUUID(), items(item(enough, 2), item(tooFew, 2), item(neverSeen, 1)));

    ConsumerRecord<String, String> answer = answerTo(order);
    assertThat(typeOf(answer)).isEqualTo("StockRejected");
    assertThat(answer.value())
        .contains(tooFew.toString(), neverSeen.toString())
        .doesNotContain(enough.toString());
    stock.expectReserved(enough, 0);
    stock.expectReserved(tooFew, 0);
  }

  @Test
  void reservesOnceWhenTheSameMessageArrivesTwice() {
    UUID lamp = stock.newProduct(5);
    UUID order = UUID.randomUUID();
    UUID message = UUID.randomUUID();

    send(order, message, items(item(lamp, 2)));
    send(order, message, items(item(lamp, 2)));
    send(order, UUID.randomUUID(), "{broken");

    waitForDeadLetter(order);
    stock.expectReserved(lamp, 2);
    assertThat(kafka.waitFor(InventoryTopics.EVENTS, order, 1)).hasSize(1);
  }

  @Test
  void setsASecondCommandForTheSameOrderAside() {
    UUID lamp = stock.newProduct(5);
    UUID order = UUID.randomUUID();

    send(order, UUID.randomUUID(), items(item(lamp, 2)));
    send(order, UUID.randomUUID(), items(item(lamp, 2)));

    waitForDeadLetter(order);
    stock.expectReserved(lamp, 2);
  }

  @Test
  void neverGivesStockBackForANegativeQuantity() {
    UUID lamp = stock.newProduct(5);
    UUID order = UUID.randomUUID();
    send(UUID.randomUUID(), UUID.randomUUID(), items(item(lamp, 3)));

    send(order, UUID.randomUUID(), items(item(lamp, -3)));

    waitForDeadLetter(order);
    stock.expectReserved(lamp, 3);
  }

  @Test
  void acceptsFieldsItDoesNotKnow() {
    UUID lamp = stock.newProduct(5);
    UUID order = UUID.randomUUID();

    kafka.send(
        InventoryTopics.COMMANDS,
        order,
        UUID.randomUUID(),
        "ReserveStock",
        """
        {"orderId": "%s", "gift": true, "items": [{"productId": "%s", "quantity": 1, "x": 1}]}
        """
            .formatted(order, lamp));

    assertThat(typeOf(answerTo(order))).isEqualTo("StockReserved");
  }

  private void send(UUID order, UUID message, String items) {
    kafka.send(
        InventoryTopics.COMMANDS,
        order,
        message,
        "ReserveStock",
        "{\"orderId\": \"" + order + "\", \"items\": " + items + "}");
  }

  private ConsumerRecord<String, String> answerTo(UUID order) {
    return kafka.waitFor(InventoryTopics.EVENTS, order, 1).getFirst();
  }

  private void waitForDeadLetter(UUID order) {
    kafka.waitFor(InventoryTopics.COMMANDS + "-dlt", order, 1);
  }

  private static String items(String... items) {
    return "[" + String.join(",", items) + "]";
  }

  private static String item(UUID product, int quantity) {
    return "{\"productId\": \"" + product + "\", \"quantity\": " + quantity + "}";
  }
}
