package io.github.divyesh5981.order.support;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Scope;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Moves one order along, by playing Inventory and Payment. */
@TestComponent
@Lazy
@Scope("prototype")
public class OrderInProgress {

  private static final UUID LAMP = new UUID(0, 1);

  private final RestTestClient client;
  private final FakeShop shop;
  private final KafkaProbe kafka;

  private Customer customer;
  private UUID id;

  OrderInProgress(RestTestClient client, FakeShop shop, KafkaProbe kafka) {
    this.client = client;
    this.shop = shop;
    this.kafka = kafka;
  }

  public UUID id() {
    return id;
  }

  public void place() {
    shop.reset();
    customer = Customer.of(client);
    shop.cartOf(customer.token(), item(LAMP, 2));
    shop.catalogSells(product(LAMP, "Lamp", "10.00", "USD"));
    String answer =
        customer
            .order(newKey(), "20", "USD")
            .expectStatus()
            .isAccepted()
            .returnResult(String.class)
            .getResponseBody();
    id = UUID.fromString(JsonPath.read(answer, "$.id"));
  }

  public void reserveStock() {
    tell(OrderTopics.INVENTORY_EVENTS, "StockReserved", "STOCK_RESERVED");
  }

  public void rejectStock() {
    tell(OrderTopics.INVENTORY_EVENTS, "StockRejected", "CANCELLED");
  }

  public void confirmPayment() {
    tell(OrderTopics.PAYMENT_EVENTS, "PaymentSucceeded", "CONFIRMED");
  }

  public void refusePayment() {
    tell(OrderTopics.PAYMENT_EVENTS, "PaymentRefused", "CANCELLING");
  }

  public void giveStockBack() {
    tell(OrderTopics.INVENTORY_EVENTS, "StockReleased", "CANCELLED");
  }

  public void waitUntil(String status) {
    await()
        .untilAsserted(() -> customer.look(id).expectBody().jsonPath("$.status").isEqualTo(status));
  }

  /** The message that Order really put into Kafka. The first one about this order has number 1. */
  public ConsumerRecord<String, String> sent(String topic, int number) {
    return kafka.waitFor(topic, id, number).get(number - 1);
  }

  private void tell(String topic, String type, String leadsTo) {
    kafka.send(topic, id, UUID.randomUUID(), type, "{\"orderId\": \"" + id + "\"}");
    waitUntil(leadsTo);
  }
}
