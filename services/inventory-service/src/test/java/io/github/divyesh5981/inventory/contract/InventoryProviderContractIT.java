package io.github.divyesh5981.inventory.contract;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Inventory keeps what it promised to the services that listen to it. */
@IntegrationTest
@Provider("inventory-service")
@PactFolder("../../contracts")
class InventoryProviderContractIT {

  @Autowired private RestTestClient client;
  @Autowired private KafkaProbe kafka;

  private final UUID order = UUID.randomUUID();

  @BeforeEach
  void readOurMessages(PactVerificationContext contract) {
    contract.setTarget(new MessageTestTarget(List.of(getClass().getPackageName())));
  }

  @TestTemplate
  @ExtendWith(PactVerificationSpring7Provider.class)
  void keepsTheContract(PactVerificationContext contract) {
    contract.verifyInteraction();
  }

  @PactVerifyProvider("the news that stock is reserved")
  MessageAndMetadata stockReserved() {
    reserve(new StockApi(client).newProduct(5));
    return answer(1);
  }

  @PactVerifyProvider("the news that stock is missing")
  MessageAndMetadata stockRejected() {
    reserve(new StockApi(client).newProduct(0));
    return answer(1);
  }

  @PactVerifyProvider("the news that stock was given back")
  MessageAndMetadata stockReleased() {
    reserve(new StockApi(client).newProduct(5));
    command("ReleaseStock", "{\"orderId\": \"" + order + "\"}");
    return answer(2);
  }

  private void reserve(UUID product) {
    command(
        "ReserveStock",
        """
        {"orderId": "%s", "items": [{"productId": "%s", "quantity": 1}]}
        """
            .formatted(order, product));
  }

  private void command(String type, String body) {
    kafka.send(InventoryTopics.COMMANDS, order, UUID.randomUUID(), type, body);
  }

  private MessageAndMetadata answer(int number) {
    return MessageContract.asSent(
        kafka.waitFor(InventoryTopics.EVENTS, order, number).get(number - 1));
  }
}
