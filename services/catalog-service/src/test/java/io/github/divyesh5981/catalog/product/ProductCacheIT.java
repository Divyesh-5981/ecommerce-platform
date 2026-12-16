package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ProductCacheIT {

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;
  @Autowired private JdbcClient jdbc;
  @Autowired private StringRedisTemplate redis;

  private UUID id;

  @BeforeEach
  void readAProductOnce() {
    Money price = new Money(BigDecimal.TEN, Currency.getInstance("USD"));
    String sku = "CACHE-" + System.nanoTime();
    id =
        products
            .save(new Product(sku, "Old name", "", price, categories.requireBySlug("home")))
            .getId();
    assertThat(nameOfProduct()).isEqualTo("Old name");
  }

  @Test
  void answersFromTheCacheWithoutAskingTheDatabase() {
    renameBehindTheServicesBack();

    assertThat(nameOfProduct()).isEqualTo("Old name");
  }

  @Test
  void forgetsTheProductWhenItIsUpdated() {
    client
        .put()
        .uri("/api/v1/products/{id}", id)
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            """
            {"version": 0, "name": "New name", "description": "",
             "price": {"amount": 10, "currency": "USD"}, "category": "home"}
            """)
        .exchange()
        .expectStatus()
        .isOk();

    assertThat(nameOfProduct()).isEqualTo("New name");
  }

  @Test
  void forgetsTheProductWhenItIsArchived() {
    client.delete().uri("/api/v1/products/{id}", id).exchange().expectStatus().isNoContent();

    client.get().uri("/api/v1/products/{id}", id).exchange().expectStatus().isNotFound();
  }

  @Test
  void keepsAnEntryForOneMinuteAtMost() {
    assertThat(redis.getExpire("products-v1::" + id)).isBetween(1L, 60L);
  }

  @Test
  void neverUsesTheCacheForALookupBecauseOrdersNeedTheRealPrice() {
    renameBehindTheServicesBack();

    client
        .get()
        .uri("/api/v1/products/lookup?ids=" + id)
        .exchange()
        .expectBody()
        .jsonPath("$[0].name")
        .isEqualTo("Changed in the database");
  }

  private void renameBehindTheServicesBack() {
    jdbc.sql("UPDATE product SET name = 'Changed in the database' WHERE id = ?").param(id).update();
  }

  private String nameOfProduct() {
    return client
        .get()
        .uri("/api/v1/products/{id}", id)
        .exchange()
        .expectStatus()
        .isOk()
        .returnResult(ProductResponse.class)
        .getResponseBody()
        .name();
  }
}
