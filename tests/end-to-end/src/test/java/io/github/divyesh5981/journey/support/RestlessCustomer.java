package io.github.divyesh5981.journey.support;

import static org.awaitility.Awaitility.await;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.ExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Orders nonstop, and tries again with the same key when the shop gives no clear answer. */
public final class RestlessCustomer {

  private static final int PRICE = 10;

  private final RestTestClient client;
  private final Random random;
  private final Set<UUID> acceptedOrders = new HashSet<>();

  private RestlessCustomer(RestTestClient client, int number) {
    this.client = client;
    this.random = new Random(number);
  }

  public static List<RestlessCustomer> open(int accounts) {
    var keycloak = new Accounts();
    return IntStream.range(0, accounts)
        .mapToObj(number -> {
          String email = "storm-" + number + "@example.com";
          keycloak.open(email);
          return new RestlessCustomer(Gateway.as(email), number);
        })
        .toList();
  }

  /** One order in five is for the scarce product. That is still far more than there is. */
  public void shopUntil(Instant end, UUID scarce, UUID common) {
    while (Instant.now().isBefore(end)) {
      buy(random.nextInt(5) == 0 ? scarce : common, 1 + random.nextInt(3));
    }
  }

  public Set<UUID> acceptedOrders() {
    return acceptedOrders;
  }

  private void buy(UUID product, int quantity) {
    String card = random.nextInt(5) == 0 ? Customer.REFUSED_CARD : Customer.GOOD_CARD;
    String key = UUID.randomUUID().toString();
    untilClear(() -> client.delete().uri("/api/v1/cart").exchange().returnResult(Void.class));
    untilClear(() ->
        client
            .put()
            .uri("/api/v1/cart/items/" + product)
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("quantity", quantity))
            .exchange()
            .returnResult(Void.class));
    EntityExchangeResult<Customer.Order> answer =
        untilClear(() ->
            client
                .post()
                .uri("/api/v1/orders")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .body(
                    Map.of(
                        "expectedTotal",
                        Map.of("amount", BigDecimal.valueOf(PRICE * quantity), "currency", "USD"),
                        "paymentMethod",
                        card))
                .exchange()
                .expectBody(Customer.Order.class)
                .returnResult());
    if (answer.getStatus().isSameCodeAs(HttpStatus.ACCEPTED)) {
      acceptedOrders.add(answer.getResponseBody().id());
    }
  }

  private static <T extends ExchangeResult> T untilClear(Supplier<T> request) {
    return await()
        .atMost(Duration.ofMinutes(2))
        .pollDelay(Duration.ZERO)
        .pollInterval(Duration.ofMillis(200))
        .ignoreExceptions()
        .until(request::get, answer -> isClear(answer.getStatus()));
  }

  private static boolean isClear(HttpStatusCode status) {
    return !status.is5xxServerError();
  }
}
