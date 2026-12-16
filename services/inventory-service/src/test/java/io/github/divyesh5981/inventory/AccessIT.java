package io.github.divyesh5981.inventory;

import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class AccessIT {

  @Autowired private RestTestClient client;

  @Test
  void hidesStockFromAnyoneWithoutALogin() {
    client
        .get()
        .uri("/api/v1/stock/" + UUID.randomUUID())
        .exchange()
        .expectStatus()
        .isUnauthorized();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/api/v1/stock/", "/api/1/stock/"})
  void refusesACustomer(String path) {
    client
        .get()
        .uri(path + UUID.randomUUID())
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenFor("alice", "customer")))
        .exchange()
        .expectStatus()
        .isForbidden();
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
        .jsonPath("$.paths['/api/v1/stock/{productId}'].put")
        .exists();
  }
}
