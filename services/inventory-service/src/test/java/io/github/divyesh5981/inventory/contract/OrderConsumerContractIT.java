package io.github.divyesh5981.inventory.contract;

import static io.github.divyesh5981.support.test.MessageContract.aboutAnOrder;
import static io.github.divyesh5981.support.test.MessageContract.ofType;
import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

/** What Inventory needs from Order. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service", providerType = ProviderType.ASYNCH)
class OrderConsumerContractIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private RestTestClient client;
  @Autowired private KafkaProbe kafka;

  private final UUID order = UUID.randomUUID();
  private StockApi stock;

  @BeforeEach
  void stockFiveLamps() {
    stock = new StockApi(client);
    stock.set(LAMP, 5).expectStatus().isOk();
  }

  @Pact(consumer = "inventory-service", provider = "order-service")
  V4Pact reserveStock(MessagePactBuilder order) {
    return order
        .expectsToReceive("the command to reserve stock")
        .withMetadata(ofType("ReserveStock"))
        .withContent(
            aboutAnOrder(body ->
                body.minArrayLike(
                    "items", 1, item -> item.uuid("productId", LAMP).integerType("quantity", 2))))
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "inventory-service", provider = "order-service")
  V4Pact releaseStock(MessagePactBuilder order) {
    return order
        .expectsToReceive("the command to give stock back")
        .withMetadata(ofType("ReleaseStock"))
        .withContent(aboutAnOrder())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "reserveStock")
  void reservesWhatOrderAsksFor(List<AsynchronousMessage> command) {
    MessageContract.send(kafka, InventoryTopics.COMMANDS, order, command);

    expectAnswer(1, "StockReserved");
  }

  @Test
  @PactTestFor(pactMethod = "releaseStock")
  void givesStockBackWhenOrderAsksForIt(List<AsynchronousMessage> command) {
    MessageContract.send(kafka, InventoryTopics.COMMANDS, order, command);

    expectAnswer(1, "StockReleased");
  }

  private void expectAnswer(int count, String type) {
    assertThat(kafka.waitFor(InventoryTopics.EVENTS, order, count).getLast())
        .extracting(KafkaProbe::typeOf)
        .isEqualTo(type);
  }
}
