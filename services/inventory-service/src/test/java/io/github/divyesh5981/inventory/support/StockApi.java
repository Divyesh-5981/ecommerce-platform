package io.github.divyesh5981.inventory.support;

import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/** An admin who looks at stock and changes it. */
public record StockApi(RestTestClient client) {

  private static final String ADMIN = FakeKeycloak.tokenFor("adam", "admin");

  public ResponseSpec set(UUID productId, Object onHand) {
    return client
        .put()
        .uri("/api/v1/stock/" + productId)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"onHand\": " + onHand + "}")
        .exchange();
  }

  public ResponseSpec get(UUID productId) {
    return client
        .get()
        .uri("/api/v1/stock/" + productId)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .exchange();
  }

  public UUID newProduct(int onHand) {
    UUID productId = UUID.randomUUID();
    set(productId, onHand).expectStatus().isOk();
    return productId;
  }

  public void expectReserved(UUID productId, int reserved) {
    get(productId).expectStatus().isOk().expectBody().jsonPath("$.reserved").isEqualTo(reserved);
  }
}
