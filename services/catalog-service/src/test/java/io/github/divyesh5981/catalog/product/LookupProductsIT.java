package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class LookupProductsIT {

  @Autowired private RestTestClient client;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;

  @Test
  void returnsOnlyTheProductsThatCanBeBought() {
    Product active = products.save(product("LOOKUP-ACTIVE"));
    Product archived = product("LOOKUP-ARCHIVED");
    archived.archive();
    products.save(archived);

    lookup(active.getId() + "," + archived.getId() + "," + UUID.randomUUID())
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$[*].sku")
        .isEqualTo(List.of("LOOKUP-ACTIVE"));
  }

  @Test
  void refusesMoreThanFiftyIds() {
    String tooMany =
        Stream.generate(UUID::randomUUID)
            .limit(51)
            .map(UUID::toString)
            .collect(Collectors.joining(","));

    lookup(tooMany)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[0].field")
        .isEqualTo("ids");
  }

  @Test
  void refusesAnEmptyList() {
    lookup("").expectStatus().isBadRequest();
  }

  private ResponseSpec lookup(String ids) {
    return client.get().uri("/api/v1/products/lookup?ids=" + ids).exchange();
  }

  private Product product(String sku) {
    Money price = new Money(BigDecimal.TEN, Currency.getInstance("USD"));
    return new Product(sku, "Desk lamp", "", price, categories.requireBySlug("home"));
  }
}
