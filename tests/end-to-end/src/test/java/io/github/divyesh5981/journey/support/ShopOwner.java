package io.github.divyesh5981.journey.support;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Puts new products on sale. Each journey gets its own, so journeys do not disturb each other. */
public final class ShopOwner {

  private final RestTestClient client = Gateway.as("adam");

  public UUID sells(String name, String price, int onHand) {
    UUID product =
        client
            .post()
            .uri("/api/v1/products")
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                Map.of(
                    "sku",
                    "JOURNEY-" + System.nanoTime(),
                    "name",
                    name,
                    "description",
                    "From an end-to-end test",
                    "price",
                    Map.of("amount", new BigDecimal(price), "currency", "USD"),
                    "category",
                    "home"))
            .exchange()
            .expectStatus()
            .isCreated()
            .expectBody(Product.class)
            .returnResult()
            .getResponseBody()
            .id();
    client
        .put()
        .uri(stockOf(product))
        .contentType(MediaType.APPLICATION_JSON)
        .body(Map.of("onHand", onHand))
        .exchange()
        .expectStatus()
        .isOk();
    return product;
  }

  public Stock looksAtStockOf(UUID product) {
    return client
        .get()
        .uri(stockOf(product))
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(Stock.class)
        .returnResult()
        .getResponseBody();
  }

  private static String stockOf(UUID product) {
    return "/api/v1/stock/" + product;
  }

  private record Product(UUID id) {}

  public record Stock(int reserved, int free) {}
}
