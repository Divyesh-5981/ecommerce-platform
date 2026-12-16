package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.ConfigurableTransactionManager;
import org.springframework.transaction.TransactionExecution;
import org.springframework.transaction.TransactionExecutionListener;

@IntegrationTest
class ProductCacheIT {

  private static final String ADMIN = FakeKeycloak.tokenFor("adam", "admin");

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;
  @Autowired private JdbcClient jdbc;
  @Autowired private StringRedisTemplate redis;
  @Autowired private ConfigurableTransactionManager transactions;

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
    renameThroughTheApi();

    assertThat(nameOfProduct()).isEqualTo("New name");
  }

  /** Removed any earlier, another request could read the old product and store it again. */
  @Test
  void forgetsTheProductOnlyAfterTheChangeIsCommitted() {
    AtomicBoolean cachedDuringCommit = new AtomicBoolean();
    var listenersBefore = List.copyOf(transactions.getTransactionExecutionListeners());
    transactions.addListener(
        new TransactionExecutionListener() {
          @Override
          public void beforeCommit(TransactionExecution transaction) {
            cachedDuringCommit.set(redis.hasKey("products-v1::" + id));
          }
        });
    try {
      renameThroughTheApi();
    } finally {
      transactions.setTransactionExecutionListeners(listenersBefore);
    }

    assertThat(cachedDuringCommit).isTrue();
    assertThat(redis.hasKey("products-v1::" + id)).isFalse();
  }

  @Test
  void forgetsTheProductWhenItIsArchived() {
    client
        .delete()
        .uri("/api/v1/products/{id}", id)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .exchange()
        .expectStatus()
        .isNoContent();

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

  private void renameThroughTheApi() {
    client
        .put()
        .uri("/api/v1/products/{id}", id)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            """
            {"version": 0, "name": "New name", "description": "",
             "price": {"amount": 10, "currency": "USD"}, "category": "home"}
            """)
        .exchange()
        .expectStatus()
        .isOk();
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
