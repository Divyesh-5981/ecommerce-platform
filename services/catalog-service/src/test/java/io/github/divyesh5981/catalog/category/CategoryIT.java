package io.github.divyesh5981.catalog.category;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class CategoryIT {

  @Autowired private RestTestClient client;

  @Test
  void listsCategoriesByName() {
    client
        .get()
        .uri("/api/v1/categories")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [{"slug": "books", "name": "Books"},
             {"slug": "electronics", "name": "Electronics"},
             {"slug": "home", "name": "Home"},
             {"slug": "toys", "name": "Toys"}]
            """);
  }
}
