package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class ReadProductIT {

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;

  @Test
  void returnsAProduct() {
    Product lamp = products.save(lamp("READ-LAMP"));

    get(lamp.getId().toString())
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            {"sku": "READ-LAMP",
             "name": "Desk lamp",
             "description": "Warm light",
             "price": {"amount": 19.99, "currency": "USD"},
             "category": {"slug": "home", "name": "Home"},
             "version": 0}
            """);
  }

  @Test
  void hidesAnArchivedProduct() {
    Product lamp = lamp("READ-ARCHIVED");
    lamp.archive();
    products.save(lamp);

    get(lamp.getId().toString()).expectStatus().isNotFound();
  }

  @Test
  void explainsThatAProductIsMissing() {
    get(UUID.randomUUID().toString())
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("PRODUCT_NOT_FOUND");
  }

  @Test
  void refusesAnIdThatIsNotAUuid() {
    get("42")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("BAD_REQUEST");
  }

  private ResponseSpec get(String id) {
    return client.get().uri("/api/v1/products/{id}", id).exchange();
  }

  private Product lamp(String sku) {
    return new Product(
        sku,
        "Desk lamp",
        "Warm light",
        new Money(new BigDecimal("19.99"), Currency.getInstance("USD")),
        categories.requireBySlug("home"));
  }
}
