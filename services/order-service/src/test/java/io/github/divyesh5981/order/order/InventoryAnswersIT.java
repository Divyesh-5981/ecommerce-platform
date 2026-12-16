package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.Customer;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class InventoryAnswersIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private RestTestClient client;
  @Autowired private FakeShop shop;
  @Autowired private KafkaProbe kafka;

  private Customer alice;
  private UUID order;

  @BeforeEach
  void placeAnOrder() {
    shop.reset();
    alice = Customer.of(client);
    shop.cartOf(alice.token(), item(LAMP, 1));
    shop.catalogSells(product(LAMP, "Lamp", "10.00", "USD"));
    order =
        alice
            .order(newKey(), "10", "USD")
            .expectStatus()
            .isAccepted()
            .returnResult(OrderResponse.class)
            .getResponseBody()
            .id();
  }

  @Test
  void goesOnWhenTheStockIsReserved() {
    answer(order, UUID.randomUUID(), "StockReserved");

    waitUntil(OrderStatus.STOCK_RESERVED, null);
  }

  @Test
  void cancelsTheOrderAndSaysWhyWhenStockIsMissing() {
    answer(order, UUID.randomUUID(), "StockRejected");

    waitUntil(OrderStatus.CANCELLED, CancelReason.OUT_OF_STOCK);
  }

  @Test
  void ignoresTheSameAnswerTwice() {
    UUID message = UUID.randomUUID();
    answer(order, message, "StockReserved");
    answer(order, message, "StockReserved");
    answer(order, UUID.randomUUID(), "StockRejected");

    assertThat(kafka.waitFor(OrderTopics.INVENTORY_EVENTS + "-dlt", order, 1))
        .as("only the last one is a problem")
        .hasSize(1);
    waitUntil(OrderStatus.STOCK_RESERVED, null);
  }

  @Test
  void neverChangesADecidedOrderAndSetsTheLateAnswerAside() {
    answer(order, UUID.randomUUID(), "StockRejected");
    answer(order, UUID.randomUUID(), "StockReserved");

    kafka.waitFor(OrderTopics.INVENTORY_EVENTS + "-dlt", order, 1);
    waitUntil(OrderStatus.CANCELLED, CancelReason.OUT_OF_STOCK);
  }

  @Test
  void setsAnAnswerAboutAnUnknownOrderAside() {
    UUID unknown = UUID.randomUUID();

    answer(unknown, UUID.randomUUID(), "StockReserved");

    kafka.waitFor(OrderTopics.INVENTORY_EVENTS + "-dlt", unknown, 1);
  }

  private void answer(UUID order, UUID message, String type) {
    String body = "{\"orderId\": \"" + order + "\", \"missingProductIds\": [\"" + LAMP + "\"]}";
    kafka.send(OrderTopics.INVENTORY_EVENTS, order, message, type, body);
  }

  private void waitUntil(OrderStatus status, CancelReason reason) {
    await()
        .untilAsserted(() -> {
          OrderResponse now = alice.look(order).returnResult(OrderResponse.class).getResponseBody();
          assertThat(now.status()).isEqualTo(status);
          assertThat(now.cancelReason()).isEqualTo(reason);
        });
  }
}
