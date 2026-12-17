package io.github.divyesh5981.journey.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/** A person with an account. Everything goes through the gateway, as from a browser. */
public final class Customer {

  public static final String GOOD_CARD = "pm_card_visa";
  public static final String REFUSED_CARD = "pm_card_visa_chargeDeclined";

  private static final String CART = "/api/v1/cart";
  private static final String ORDERS = "/api/v1/orders";
  private static final Duration LONGEST_WAIT = Duration.ofSeconds(60);

  // A real page asks about twice per second. More would use up the customer's own limit.
  private static final Duration BETWEEN_LOOKS = Duration.ofMillis(500);

  private final RestTestClient client;
  private final String email;

  private Customer(RestTestClient client, String email) {
    this.client = client;
    this.email = email;
  }

  /** Alice and Bob come from the realm file of Keycloak. Their carts are empty after this. */
  public static Customer logIn(String name) {
    var customer = new Customer(Gateway.as(name), name + "@example.com");
    customer.client.delete().uri(CART).exchange().expectStatus().isNoContent();
    return customer;
  }

  public String email() {
    return email;
  }

  public void putsIntoCart(UUID product, int quantity) {
    client
        .put()
        .uri(CART + "/items/" + product)
        .contentType(MediaType.APPLICATION_JSON)
        .body(Map.of("quantity", quantity))
        .exchange()
        .expectStatus()
        .isNoContent();
  }

  public List<CartItem> cart() {
    return List.of(answerOf(looksAtCart(), CartItem[].class));
  }

  public ResponseSpec looksAtCart() {
    return client.get().uri(CART + "/items").exchange();
  }

  public Order orders(String total, String card) {
    ResponseSpec answer =
        client
            .post()
            .uri(ORDERS)
            .header("Idempotency-Key", UUID.randomUUID().toString())
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                Map.of(
                    "expectedTotal",
                    Map.of("amount", new BigDecimal(total), "currency", "USD"),
                    "paymentMethod",
                    card))
            .exchange();
    answer.expectStatus().isAccepted();
    return answerOf(answer, Order.class);
  }

  public Order looksAt(Order order) {
    return answerOf(client.get().uri(ORDERS + "/" + order.id()).exchange(), Order.class);
  }

  public Order waitsFor(Order order, String status) {
    return await("order " + order.id() + " is " + status)
        .atMost(LONGEST_WAIT)
        .pollInterval(BETWEEN_LOOKS)
        .until(() -> looksAt(order), now -> now.status().equals(status));
  }

  /** Decided means that nothing will happen any more. */
  public Order waitsForTheEndOf(Order order) {
    return await("order " + order.id() + " is decided")
        .atMost(LONGEST_WAIT)
        .pollInterval(BETWEEN_LOOKS)
        .until(
            () -> looksAt(order), now -> List.of("CONFIRMED", "CANCELLED").contains(now.status()));
  }

  public void waitsForCart(List<CartItem> expected) {
    await()
        .atMost(LONGEST_WAIT)
        .pollInterval(BETWEEN_LOOKS)
        .untilAsserted(() -> assertThat(cart()).isEqualTo(expected));
  }

  private static <T> T answerOf(ResponseSpec answer, Class<T> type) {
    return answer
        .expectStatus()
        .is2xxSuccessful()
        .expectBody(type)
        .returnResult()
        .getResponseBody();
  }

  public record CartItem(UUID productId, int quantity) {}

  public record Order(UUID id, String status, String cancelReason) {}
}
