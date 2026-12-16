package io.github.divyesh5981.cart.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.cart.CartTopics;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.security.CustomerId;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Plays Order. A cart must lose exactly what was bought, however often the message arrives. */
@IntegrationTest
class BoughtItemsIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final UUID CHAIR = new UUID(0, 2);
  private static final UUID DESK = new UUID(0, 3);

  @Autowired private CartStore carts;
  @Autowired private KafkaProbe kafka;

  private final CustomerId alice = new CustomerId(UUID.randomUUID().toString());
  private final UUID order = UUID.randomUUID();

  @Test
  void takesOutWhatWasBoughtAndKeepsWhatWasAddedSince() {
    carts.setQuantity(alice, LAMP, 5);
    carts.setQuantity(alice, CHAIR, 1);
    carts.setQuantity(alice, DESK, 1);

    confirm(UUID.randomUUID(), item(LAMP, 2), item(CHAIR, 1));

    expectCart(Map.of(LAMP, 3, DESK, 1));
  }

  @Test
  void takesOutOnceEvenIfTheSameOrderArrivesAgain() {
    carts.setQuantity(alice, LAMP, 5);
    UUID message = UUID.randomUUID();
    confirm(message, item(LAMP, 2));
    confirm(message, item(LAMP, 2));
    confirm(UUID.randomUUID(), item(LAMP, 2));

    waitForAMessageAfterThese();

    expectCart(Map.of(LAMP, 3));
  }

  @Test
  void doesNotMindItemsThatTheCustomerRemovedOrReduced() {
    carts.setQuantity(alice, LAMP, 1);

    confirm(UUID.randomUUID(), item(LAMP, 2), item(CHAIR, 1));

    expectCart(Map.of());
  }

  @Test
  void keepsTheCartWhenAnOrderIsCancelled() {
    carts.setQuantity(alice, LAMP, 1);
    kafka.send(
        CartTopics.ORDER_EVENTS,
        order,
        UUID.randomUUID(),
        "OrderCancelled",
        "{\"orderId\": \"" + order + "\", \"customerId\": \"" + alice.value() + "\"}");

    waitForAMessageAfterThese();

    expectCart(Map.of(LAMP, 1));
  }

  @Test
  void neverFillsACartWithANegativeQuantity() {
    carts.setQuantity(alice, LAMP, 1);

    confirm(UUID.randomUUID(), item(LAMP, -5));

    kafka.waitFor(CartTopics.ORDER_EVENTS + "-dlt", order, 1);
    expectCart(Map.of(LAMP, 1));
  }

  /** The same key keeps the order, so once this one is set aside the others were handled. */
  private void waitForAMessageAfterThese() {
    kafka.send(CartTopics.ORDER_EVENTS, order, UUID.randomUUID(), "OrderConfirmed", "{broken");
    kafka.waitFor(CartTopics.ORDER_EVENTS + "-dlt", order, 1);
  }

  private void confirm(UUID message, String... items) {
    String body =
        """
        {"orderId": "%s", "customerId": "%s", "contactEmail": "a@example.com", "items": [%s]}
        """
            .formatted(order, alice.value(), String.join(",", items));
    kafka.send(CartTopics.ORDER_EVENTS, order, message, "OrderConfirmed", body);
  }

  private void expectCart(Map<UUID, Integer> expected) {
    await()
        .untilAsserted(
            () -> assertThat(carts.quantities(alice)).containsExactlyInAnyOrderEntriesOf(expected));
  }

  private static String item(UUID product, int quantity) {
    return "{\"productId\": \""
        + product
        + "\", \"name\": \"Any\", \"quantity\": "
        + quantity
        + "}";
  }
}
