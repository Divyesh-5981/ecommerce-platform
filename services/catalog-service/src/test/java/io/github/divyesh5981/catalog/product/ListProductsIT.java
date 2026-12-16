package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class ListProductsIT {

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;
  @Autowired private EntityManagerFactory entityManagerFactory;

  @BeforeEach
  void startWithFourProducts() {
    products.deleteAll();
    save("LIST-1", "Atlas", "books");
    save("LIST-2", "Robot", "toys");
    save("LIST-3", "Robot", "toys");
    save("LIST-4", "Zebra", "toys");
  }

  @Test
  void filtersByCategory() {
    list("?category=toys")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.items[*].sku")
        .isEqualTo(skus("LIST-2", "LIST-3", "LIST-4"))
        .jsonPath("$.totalItems")
        .isEqualTo(3);
  }

  @Test
  void neverRepeatsAProductAcrossPagesWhenNamesAreEqual() {
    list("?size=2&page=0")
        .expectBody()
        .jsonPath("$.items[*].sku")
        .isEqualTo(skus("LIST-1", "LIST-2"));
    list("?size=2&page=1")
        .expectBody()
        .jsonPath("$.items[*].sku")
        .isEqualTo(skus("LIST-3", "LIST-4"));
  }

  @Test
  void leavesOutArchivedProducts() {
    Product atlas =
        products.findAll().stream()
            .filter(p -> p.getSku().equals("LIST-1"))
            .findFirst()
            .orElseThrow();
    atlas.archive();
    products.save(atlas);

    list("?category=books").expectBody().jsonPath("$.totalItems").isEqualTo(0);
  }

  @Test
  void returnsAnEmptyPagePastTheEnd() {
    list("?page=50")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.items")
        .isEmpty()
        .jsonPath("$.totalItems")
        .isEqualTo(4);
  }

  @ParameterizedTest
  @CsvSource({"?size=0, size", "?size=101, size", "?page=-1, page", "?page=1001, page"})
  void refusesAPageThatIsOutOfRange(String query, String field) {
    list(query)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("VALIDATION_FAILED")
        .jsonPath("$.errors[0].field")
        .isEqualTo(field);
  }

  @Test
  void refusesAnUnknownCategory() {
    list("?category=cars")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("UNKNOWN_CATEGORY");
  }

  @Test
  void needsTheSameNumberOfQueriesForOneProductOrMany() {
    assertThat(queriesFor("?size=1")).isEqualTo(queriesFor("?size=3"));
  }

  private long queriesFor(String query) {
    Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    statistics.setStatisticsEnabled(true);
    statistics.clear();
    list(query).expectStatus().isOk();
    return statistics.getPrepareStatementCount();
  }

  private ResponseSpec list(String query) {
    return client.get().uri("/api/v1/products" + query).exchange();
  }

  private void save(String sku, String name, String category) {
    Money price = new Money(BigDecimal.TEN, Currency.getInstance("USD"));
    products.save(new Product(sku, name, "", price, categories.requireBySlug(category)));
  }

  private static List<String> skus(String... skus) {
    return List.of(skus);
  }
}
