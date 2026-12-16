package io.github.divyesh5981.cart.cart;

import static io.github.divyesh5981.cart.support.FakeCatalog.product;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.cart.support.FakeCatalog;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class CartIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final UUID CHAIR = new UUID(0, 2);

  @Autowired private RestTestClient client;
  @Autowired private FakeCatalog catalog;
  @Autowired private CircuitBreakerRegistry circuitBreakers;
  @Autowired private StringRedisTemplate redis;

  private final String customer = UUID.randomUUID().toString();
  private final String token = FakeKeycloak.tokenWithoutRoles(customer);

  @BeforeEach
  void sellALampAndAChair() {
    circuitBreakers.circuitBreaker("catalog").reset();
    catalog.sells(product(LAMP, "Lamp", "19.99", "USD"), product(CHAIR, "Chair", "80.50", "USD"));
  }

  @Test
  void startsEmpty() {
    view()
        .expectStatus()
        .isOk()
        .expectBody()
        .json("{'items': [], 'totals': [], 'pricesAvailable': true}".replace('\'', '"'));
    assertThat(catalog.requestCount()).isZero();
  }

  @Test
  void showsCurrentNamesPricesAndTotals() {
    put(LAMP, 3).expectStatus().isNoContent();
    put(CHAIR, 1).expectStatus().isNoContent();

    view()
        .expectBody()
        .json(
            """
            {"items": [
               {"quantity": 3, "availability": "FOR_SALE", "name": "Lamp",
                "price": {"amount": 19.99, "currency": "USD"},
                "total": {"amount": 59.97, "currency": "USD"}},
               {"quantity": 1, "availability": "FOR_SALE", "name": "Chair"}],
             "totals": [{"amount": 140.47, "currency": "USD"}],
             "pricesAvailable": true}
            """);
  }

  @Test
  void holdsTheSameQuantityWhenARequestIsRepeated() {
    put(LAMP, 3);
    put(LAMP, 3);

    view().expectBody().jsonPath("$.items[0].quantity").isEqualTo(3);
  }

  @Test
  void keepsCurrenciesApart() {
    catalog.sells(product(LAMP, "Lamp", "10.00", "USD"), product(CHAIR, "Chair", "20.00", "EUR"));
    put(LAMP, 2);
    put(CHAIR, 1);

    view()
        .expectBody()
        .jsonPath("$.totals[*].currency")
        .isEqualTo(List.of("EUR", "USD"))
        .jsonPath("$.totals[*].amount")
        .isEqualTo(List.of(20.00, 20.00));
  }

  @Test
  void showsAProductThatIsNoLongerSoldButDoesNotChargeForIt() {
    put(LAMP, 1);
    put(CHAIR, 1);
    catalog.sells(product(LAMP, "Lamp", "19.99", "USD"));

    view()
        .expectBody()
        .jsonPath("$.items[1].availability")
        .isEqualTo("NOT_FOR_SALE")
        .jsonPath("$.totals[0].amount")
        .isEqualTo(19.99);
  }

  @Test
  void refusesAProductThatIsNotSold() {
    catalog.sells();

    put(LAMP, 1)
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("PRODUCT_NOT_FOUND");
  }

  @Test
  void listsTheItemsWithoutAskingCatalog() {
    put(LAMP, 3);
    catalog.answersWith(500);

    client
        .get()
        .uri("/api/v1/cart/items")
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .json("[{\"productId\": \"" + LAMP + "\", \"quantity\": 3}]");
    assertThat(catalog.requestCount()).isZero();
  }

  @Test
  void theDocsDoNotAskForTheCustomerBecauseTheTokenNamesThem() {
    client
        .get()
        .uri("/v3/api-docs")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.paths['/api/v1/cart'].get")
        .exists()
        .jsonPath("$..parameters[?(@.name == 'customer')]")
        .isEmpty();
  }

  @Test
  void removesAnItemEvenIfTheRequestIsRepeated() {
    put(LAMP, 1);

    remove(LAMP).expectStatus().isNoContent();
    remove(LAMP).expectStatus().isNoContent();
    view().expectBody().jsonPath("$.items").isEmpty();
  }

  @Test
  void emptiesTheCart() {
    put(LAMP, 1);
    put(CHAIR, 1);

    client
        .delete()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isNoContent();

    view().expectBody().jsonPath("$.items").isEmpty();
  }

  @Test
  void keepsCustomersApart() {
    put(LAMP, 1);

    client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles("someone-else")))
        .exchange()
        .expectBody()
        .jsonPath("$.items")
        .isEmpty();
  }

  @Test
  void forgetsACartAfterThirtyDays() {
    put(LAMP, 1);

    assertThat(redis.getExpire("cart:" + customer, TimeUnit.DAYS)).isBetween(29L, 30L);
  }

  @Test
  void letsOnlyOneOfTwoRequestsTakeTheLastPlace() throws Exception {
    IntStream.rangeClosed(1, 49).forEach(i -> fillPlace(new UUID(1, i)));

    CyclicBarrier start = new CyclicBarrier(2);
    try (var executor = Executors.newFixedThreadPool(2)) {
      var lamp = executor.submit(putTogether(start, LAMP));
      var chair = executor.submit(putTogether(start, CHAIR));

      assertThat(List.of(lamp.get(), chair.get())).containsExactlyInAnyOrder(204, 409);
    }
  }

  @Test
  void letsAFullCartStillChangeAQuantity() {
    put(LAMP, 1);
    IntStream.rangeClosed(1, 49).forEach(i -> fillPlace(new UUID(1, i)));

    put(CHAIR, 1)
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("CART_FULL");
    put(LAMP, 5).expectStatus().isNoContent();
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, 100})
  void refusesAQuantityThatIsOutOfRange(int quantity) {
    put(LAMP, quantity)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[0].field")
        .isEqualTo("quantity");
  }

  @Test
  void needsALoggedInCustomer() {
    client
        .get()
        .uri("/api/v1/cart")
        .exchange()
        .expectStatus()
        .isUnauthorized()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("NOT_LOGGED_IN");
  }

  @Test
  void ignoresAHeaderThatClaimsToBeSomeoneElse() {
    put(LAMP, 1);

    client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles("attacker")))
        .header("X-Customer-Id", customer)
        .exchange()
        .expectBody()
        .jsonPath("$.items")
        .isEmpty();
  }

  private void fillPlace(UUID product) {
    redis.opsForHash().put("cart:" + customer, product.toString(), "1");
  }

  private Callable<Integer> putTogether(CyclicBarrier start, UUID product) {
    return () -> {
      start.await();
      return put(product, 1).returnResult(String.class).getStatus().value();
    };
  }

  private ResponseSpec view() {
    return client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(token))
        .exchange();
  }

  private ResponseSpec put(UUID product, int quantity) {
    return client
        .put()
        .uri("/api/v1/cart/items/{id}", product)
        .headers(headers -> headers.setBearerAuth(token))
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"quantity\": " + quantity + "}")
        .exchange();
  }

  private ResponseSpec remove(UUID product) {
    return client
        .delete()
        .uri("/api/v1/cart/items/{id}", product)
        .headers(headers -> headers.setBearerAuth(token))
        .exchange();
  }
}
