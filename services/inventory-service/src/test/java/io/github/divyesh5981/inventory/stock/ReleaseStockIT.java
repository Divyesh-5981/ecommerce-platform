package io.github.divyesh5981.inventory.stock;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Cancelling an order must give back what it held, once, and nothing of any other order. */
@IntegrationTest
class ReleaseStockIT {

  @Autowired private RestTestClient client;
  @Autowired private KafkaProbe kafka;

  private StockApi stock;
  private UUID lamp;
  private UUID chair;

  @BeforeEach
  void stockTwoProducts() {
    stock = new StockApi(client);
    lamp = stock.newProduct(5);
    chair = stock.newProduct(5);
  }

  @Test
  void givesBackOnlyWhatThisOrderHeld() {
    UUID cancelled = reserve(2, 1);
    reserve(1, 1);

    release(cancelled, UUID.randomUUID());

    expectAnswers(cancelled, "StockReserved", "StockReleased");
    stock.expectReserved(lamp, 1);
    stock.expectReserved(chair, 1);
  }

  @Test
  void givesNothingBackASecondTimeEvenForANewMessage() {
    UUID cancelled = reserve(2, 1);
    reserve(2, 1);
    UUID message = UUID.randomUUID();

    release(cancelled, message);
    release(cancelled, message);
    release(cancelled, UUID.randomUUID());

    expectAnswers(cancelled, "StockReserved", "StockReleased", "StockReleased");
    stock.expectReserved(lamp, 2);
    stock.expectReserved(chair, 1);
  }

  @Test
  void letsTheNextCustomerBuyWhatWasGivenBack() {
    UUID cancelled = reserve(5, 5);
    release(cancelled, UUID.randomUUID());
    expectAnswers(cancelled, "StockReserved", "StockReleased");

    UUID next = reserve(5, 5);

    expectAnswers(next, "StockReserved");
  }

  @Test
  void answersEvenIfTheOrderHeldNothing() {
    UUID order = UUID.randomUUID();

    release(order, UUID.randomUUID());

    expectAnswers(order, "StockReleased");
  }

  private UUID reserve(int lamps, int chairs) {
    UUID order = UUID.randomUUID();
    String body =
        """
        {"orderId": "%s", "items": [{"productId": "%s", "quantity": %d}, {"productId": "%s", "quantity": %d}]}
        """
            .formatted(order, lamp, lamps, chair, chairs);
    kafka.send(InventoryTopics.COMMANDS, order, UUID.randomUUID(), "ReserveStock", body);
    expectAnswers(order, "StockReserved");
    return order;
  }

  private void release(UUID order, UUID message) {
    kafka.send(
        InventoryTopics.COMMANDS,
        order,
        message,
        "ReleaseStock",
        "{\"orderId\": \"" + order + "\"}");
  }

  private void expectAnswers(UUID order, String... types) {
    List<String> answers =
        kafka.waitFor(InventoryTopics.EVENTS, order, types.length).stream()
            .map(KafkaProbe::typeOf)
            .toList();
    assertThat(answers).containsExactly(types);
  }
}
