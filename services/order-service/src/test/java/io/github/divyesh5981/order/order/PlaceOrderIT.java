package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;
import static io.github.divyesh5981.support.test.KafkaProbe.typeOf;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.Customer;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class PlaceOrderIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final UUID CHAIR = new UUID(0, 2);

  @Autowired private RestTestClient client;
  @Autowired private FakeShop shop;
  @Autowired private KafkaProbe kafka;
  @Autowired private JdbcClient jdbc;
  @Autowired private CircuitBreakerRegistry circuitBreakers;

  private Customer alice;

  @BeforeEach
  void putTwoLampsAndAChairInTheCart() {
    circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    shop.reset();
    alice = Customer.of(client);
    shop.cartOf(alice.token(), item(LAMP, 2), item(CHAIR, 1));
    shop.catalogSells(
        product(LAMP, "Lamp", "19.99", "USD"), product(CHAIR, "Chair", "80.50", "USD"));
  }

  @Test
  void acceptsTheOrderAtTodaysPrices() {
    ResponseSpec answer = alice.order(newKey(), "120.48", "USD").expectStatus().isAccepted();

    var result = answer.returnResult(OrderResponse.class);
    OrderResponse order = result.getResponseBody();
    assertThat(result.getResponseHeaders().getLocation())
        .hasToString("/api/v1/orders/" + order.id());
    assertThat(order.status()).isEqualTo(OrderStatus.PENDING);
    alice
        .look(order.id())
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            {"items": [
               {"productId": "%s", "name": "Lamp", "quantity": 2,
                "price": {"amount": 19.99, "currency": "USD"},
                "total": {"amount": 39.98, "currency": "USD"}},
               {"productId": "%s", "name": "Chair", "quantity": 1}],
             "total": {"amount": 120.48, "currency": "USD"}}
            """
                .formatted(LAMP, CHAIR));
  }

  @Test
  void asksInventoryToReserveTheStock() {
    UUID order = placed(newKey());

    var message = kafka.waitFor(OrderTopics.INVENTORY_COMMANDS, order, 1).getFirst();

    assertThat(typeOf(message)).isEqualTo("ReserveStock");
    assertThat(message.value())
        .isEqualTo(
            "{\"orderId\":\"%s\",\"items\":[{\"productId\":\"%s\",\"quantity\":2},{\"productId\":\"%s\",\"quantity\":1}]}"
                .formatted(order, LAMP, CHAIR));
  }

  @Test
  void doesNotShowTheCustomersTokenToCatalogWhichDoesNotNeedIt() {
    placed(newKey());

    assertThat(shop.catalogSawAToken()).isFalse();
  }

  @Test
  void givesTheFirstOrderBackWhenTheRequestIsRepeatedEvenIfTheCartIsEmptyByThen() {
    String key = newKey();
    UUID first = placed(key);
    shop.cartOf(alice.token());

    assertThat(placed(key)).isEqualTo(first);
    assertThat(ordersOf(alice)).isEqualTo(1);
  }

  @Test
  void placesOneOrderWhenTheCustomerClicksSeveralTimesAtOnce() throws Exception {
    String key = newKey();
    int clicks = 6;
    var start = new CyclicBarrier(clicks);
    Callable<UUID> click =
        () -> {
          start.await();
          return placed(key);
        };

    try (var threads = Executors.newFixedThreadPool(clicks)) {
      List<UUID> orders =
          threads.invokeAll(Stream.generate(() -> click).limit(clicks).toList()).stream()
              .map(Future::resultNow)
              .distinct()
              .toList();

      assertThat(orders).hasSize(1);
    }
    assertThat(ordersOf(alice)).isEqualTo(1);
  }

  @Test
  void refusesAKeyThatBelongsToADifferentRequest() {
    String key = newKey();
    placed(key);

    expectRefused(alice.order(key, "5.00", "USD"), "IDEMPOTENCY_KEY_REUSED");
    expectRefused(alice.order(key, "120.48", "USD", "pm_another_card"), "IDEMPOTENCY_KEY_REUSED");
  }

  @Test
  void letsTwoCustomersUseTheSameKey() {
    String key = newKey();
    UUID hers = placed(key);
    Customer bob = Customer.of(client);
    shop.cartOf(bob.token(), item(LAMP, 1));

    bob.order(key, "19.99", "USD")
        .expectStatus()
        .isAccepted()
        .expectBody()
        .jsonPath("$.id")
        .value(id -> assertThat(id).isNotEqualTo(hers.toString()));
  }

  @Test
  void saysWhichHeaderIsMissing() {
    alice
        .order(null, "120.48", "USD")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.detail")
        .value(detail -> assertThat(detail).asString().contains("Idempotency-Key"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"1", "with spaces in the key"})
  void needsAKeyThatIsHardToHitByAccident(String key) {
    alice
        .order(key, "120.48", "USD")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("VALIDATION_FAILED");
  }

  @ParameterizedTest
  @ValueSource(strings = {"4242424242424242", "", "pm_4242 4242"})
  void neverAcceptsACardNumber(String notAReference) {
    alice
        .order(newKey(), "120.48", "USD", notAReference)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("VALIDATION_FAILED");
  }

  @Test
  void needsAVerifiedEmailAddressToSendTheResultTo() {
    String unverified = FakeKeycloak.tokenWithEmail(alice.id(), "someone.else@example.com", false);
    String missing = FakeKeycloak.tokenWithoutRoles(alice.id());

    for (String token : List.of(unverified, missing)) {
      var customer = new Customer(client, alice.id(), token);
      expectRefused(customer.order(newKey(), "120.48", "USD"), "EMAIL_NOT_VERIFIED");
    }
    assertThat(ordersOf(alice)).isZero();
  }

  @Test
  void refusesAnEmptyCart() {
    shop.cartOf(alice.token());

    expectRefusedAndNotSaved("1", "CART_EMPTY");
  }

  @Test
  void refusesACartWithAProductThatIsGone() {
    shop.catalogSells(product(LAMP, "Lamp", "19.99", "USD"));

    expectRefusedAndNotSaved("39.98", "PRODUCT_NOT_FOR_SALE");
  }

  @Test
  void neverChargesADifferentTotalThanTheCustomerSaw() {
    expectRefusedAndNotSaved("120.47", "PRICE_CHANGED");
  }

  @Test
  void refusesPricesInTwoCurrencies() {
    shop.catalogSells(
        product(LAMP, "Lamp", "19.99", "USD"), product(CHAIR, "Chair", "80.50", "EUR"));

    expectRefusedAndNotSaved("120.48", "MIXED_CURRENCIES");
  }

  @Test
  void canBeRepeatedWithTheSameKeyAfterCartOrCatalogWasDown() {
    String key = newKey();
    shop.catalogIsDown();
    expectUnavailable(alice.order(key, "120.48", "USD"), "CATALOG_UNAVAILABLE");
    shop.cartIsDown();
    expectUnavailable(alice.order(key, "120.48", "USD"), "CART_UNAVAILABLE");

    putTwoLampsAndAChairInTheCart();

    placed(key);
  }

  private UUID placed(String key) {
    return alice
        .order(key, "120.48", "USD")
        .expectStatus()
        .isAccepted()
        .returnResult(OrderResponse.class)
        .getResponseBody()
        .id();
  }

  private void expectRefusedAndNotSaved(String total, String code) {
    expectRefused(alice.order(newKey(), total, "USD"), code);
    assertThat(ordersOf(alice)).isZero();
  }

  private static void expectRefused(ResponseSpec answer, String code) {
    answer.expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo(code);
  }

  private static void expectUnavailable(ResponseSpec answer, String code) {
    answer.expectStatus().isEqualTo(503).expectBody().jsonPath("$.code").isEqualTo(code);
  }

  private long ordersOf(Customer customer) {
    return jdbc.sql("SELECT count(*) FROM orders WHERE customer_id = ?")
        .param(customer.id())
        .query(Long.class)
        .single();
  }
}
