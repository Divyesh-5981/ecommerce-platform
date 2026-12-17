package io.github.divyesh5981.cart.contract;

import static io.github.divyesh5981.cart.support.FakeCatalog.product;
import static io.github.divyesh5981.support.test.MessageContract.aboutAnOrder;
import static io.github.divyesh5981.support.test.MessageContract.ofType;
import static org.awaitility.Awaitility.await;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.cart.CartTopics;
import io.github.divyesh5981.cart.support.FakeCatalog;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;

/** What Cart needs from Order. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service", providerType = ProviderType.ASYNCH)
class OrderConsumerContractIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final String BUYER = "the-buyer-in-the-contract";

  @Autowired private RestTestClient client;
  @Autowired private FakeCatalog catalog;
  @Autowired private KafkaProbe kafka;

  @Pact(consumer = "cart-service", provider = "order-service")
  V4Pact orderConfirmed(MessagePactBuilder order) {
    return order
        .expectsToReceive("the news that an order is confirmed")
        .withMetadata(ofType("OrderConfirmed"))
        .withContent(
            aboutAnOrder(body ->
                body.stringType("customerId", BUYER)
                    .minArrayLike(
                        "items",
                        1,
                        item -> item.uuid("productId", LAMP).integerType("quantity", 2))))
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "orderConfirmed")
  void takesWhatWasBoughtOutOfTheCart(List<AsynchronousMessage> news) {
    putThreeLampsIntoTheCart();

    MessageContract.send(kafka, CartTopics.ORDER_EVENTS, UUID.randomUUID(), news);

    await().untilAsserted(this::expectOneLampLeft);
  }

  private void putThreeLampsIntoTheCart() {
    catalog.sells(product(LAMP, "Lamp", "10.00", "USD"));
    client
        .put()
        .uri("/api/v1/cart/items/" + LAMP)
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles(BUYER)))
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"quantity\": 3}")
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  private void expectOneLampLeft() {
    client
        .get()
        .uri("/api/v1/cart/items")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles(BUYER)))
        .exchange()
        .expectBody()
        .json("[{\"productId\": \"" + LAMP + "\", \"quantity\": 1}]", JsonCompareMode.STRICT);
  }
}
