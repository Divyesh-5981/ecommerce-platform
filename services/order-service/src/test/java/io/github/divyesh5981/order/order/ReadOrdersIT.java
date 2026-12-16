package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;

import io.github.divyesh5981.order.support.Customer;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ReadOrdersIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private RestTestClient client;
  @Autowired private FakeShop shop;

  private Customer alice;

  @BeforeEach
  void putALampInTheCart() {
    shop.reset();
    alice = Customer.of(client);
    shop.cartOf(alice.token(), item(LAMP, 1));
    shop.catalogSells(product(LAMP, "Lamp", "10.00", "USD"));
  }

  @Test
  void listsOwnOrdersNewestFirstAndInPages() {
    UUID first = place();
    UUID second = place();
    UUID third = place();

    alice
        .get("?size=2")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.items[*].id")
        .isEqualTo(List.of(third.toString(), second.toString()))
        .jsonPath("$.totalItems")
        .isEqualTo(3);
    alice
        .get("?size=2&page=1")
        .expectBody()
        .jsonPath("$.items[*].id")
        .isEqualTo(List.of(first.toString()));
  }

  @Test
  void hidesTheOrdersOfOthersAsIfTheyDidNotExist() {
    UUID hers = place();
    Customer bob = Customer.of(client);

    bob.look(hers)
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("ORDER_NOT_FOUND");
    bob.get("").expectStatus().isOk().expectBody().jsonPath("$.totalItems").isEqualTo(0);
  }

  @Test
  void needsALogin() {
    client.get().uri("/api/v1/orders").exchange().expectStatus().isUnauthorized();
    client.get().uri("/api/1/orders").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void describesTheRealPaths() {
    client
        .get()
        .uri("/v3/api-docs")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.paths['/api/v1/orders'].post.parameters[*].name")
        .isEqualTo("Idempotency-Key");
  }

  private UUID place() {
    return alice
        .order(newKey(), "10", "USD")
        .expectStatus()
        .isAccepted()
        .returnResult(OrderResponse.class)
        .getResponseBody()
        .id();
  }
}
