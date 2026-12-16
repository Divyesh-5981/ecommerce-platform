package io.github.divyesh5981.catalog.web;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocsIT {

  @Autowired private RestTestClient client;

  @Test
  void describesTheRealPaths() {
    client
        .get()
        .uri("/v3/api-docs")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.paths['/api/v1/products'].post")
        .exists()
        .jsonPath("$.paths['/api/v1/products/{id}'].put")
        .exists()
        .jsonPath("$.paths['/api/v1/categories'].get")
        .exists();
  }

  @Test
  void doesNotRevealWhereTheServiceRuns() {
    client
        .get()
        .uri("/v3/api-docs")
        .exchange()
        .expectBody()
        .jsonPath("$.servers[*].url")
        .isEqualTo("/");
  }
}
