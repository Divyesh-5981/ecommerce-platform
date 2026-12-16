package io.github.divyesh5981.order.support;

import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/** A new customer for every test, so tests never see each other's orders. */
public record Customer(RestTestClient client, String id, String token) {

  public static Customer of(RestTestClient client) {
    String id = UUID.randomUUID().toString();
    return new Customer(client, id, FakeKeycloak.tokenWithoutRoles(id));
  }

  public static String newKey() {
    return UUID.randomUUID().toString();
  }

  public ResponseSpec order(String key, String total, String currency) {
    return client
        .post()
        .uri("/api/v1/orders")
        .headers(headers -> {
          headers.setBearerAuth(token);
          if (key != null) {
            headers.set("Idempotency-Key", key);
          }
        })
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            "{\"expectedTotal\": {\"amount\": " + total + ", \"currency\": \"" + currency + "\"}}")
        .exchange();
  }

  public ResponseSpec get(String path) {
    return client
        .get()
        .uri("/api/v1/orders" + path)
        .headers(headers -> headers.setBearerAuth(token))
        .exchange();
  }

  public ResponseSpec look(UUID order) {
    return get("/" + order);
  }
}
