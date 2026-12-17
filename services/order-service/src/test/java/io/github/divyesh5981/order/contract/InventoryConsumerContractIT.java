package io.github.divyesh5981.order.contract;

import static io.github.divyesh5981.support.test.MessageContract.aboutAnOrder;
import static io.github.divyesh5981.support.test.MessageContract.ofType;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.order.support.OrderInProgress;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What Order needs from Inventory. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "inventory-service", providerType = ProviderType.ASYNCH)
class InventoryConsumerContractIT {

  @Autowired private KafkaProbe kafka;
  @Autowired private OrderInProgress order;

  @BeforeEach
  void placeAnOrder() {
    order.place();
  }

  @Pact(consumer = "order-service", provider = "inventory-service")
  V4Pact stockReserved(MessagePactBuilder inventory) {
    return news(inventory, "the news that stock is reserved", "StockReserved");
  }

  @Pact(consumer = "order-service", provider = "inventory-service")
  V4Pact stockRejected(MessagePactBuilder inventory) {
    return news(inventory, "the news that stock is missing", "StockRejected");
  }

  @Pact(consumer = "order-service", provider = "inventory-service")
  V4Pact stockReleased(MessagePactBuilder inventory) {
    return news(inventory, "the news that stock was given back", "StockReleased");
  }

  @Test
  @PactTestFor(pactMethod = "stockReserved")
  void goesOnWhenStockIsReserved(List<AsynchronousMessage> news) {
    MessageContract.send(kafka, OrderTopics.INVENTORY_EVENTS, order.id(), news);

    order.waitUntil("STOCK_RESERVED");
  }

  @Test
  @PactTestFor(pactMethod = "stockRejected")
  void cancelsWhenStockIsMissing(List<AsynchronousMessage> news) {
    MessageContract.send(kafka, OrderTopics.INVENTORY_EVENTS, order.id(), news);

    order.waitUntil("CANCELLED");
  }

  @Test
  @PactTestFor(pactMethod = "stockReleased")
  void cancelsOnceTheStockIsBack(List<AsynchronousMessage> news) {
    order.reserveStock();
    order.refusePayment();
    MessageContract.send(kafka, OrderTopics.INVENTORY_EVENTS, order.id(), news);

    order.waitUntil("CANCELLED");
  }

  private static V4Pact news(MessagePactBuilder sender, String description, String type) {
    return sender
        .expectsToReceive(description)
        .withMetadata(ofType(type))
        .withContent(aboutAnOrder())
        .toPact(V4Pact.class);
  }
}
