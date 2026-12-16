package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.support.PostgresContainer;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "spring.data.redis.port=1")
@Import(PostgresContainer.class)
class ProductCacheOutageIT {

  @Autowired private ProductService service;
  @Autowired private ProductRepository products;
  @Autowired private CategoryService categories;

  @Test
  void readsAndWritesStillWorkWithoutRedis() {
    Money price = new Money(BigDecimal.TEN, Currency.getInstance("USD"));
    UUID id =
        products
            .save(new Product("NO-REDIS", "Lamp", "", price, categories.requireBySlug("home")))
            .getId();

    assertThat(service.find(id).name()).isEqualTo("Lamp");

    PriceRequest newPrice = new PriceRequest(BigDecimal.ONE, "USD");
    service.update(id, new UpdateProductRequest(0L, "Better lamp", "", newPrice, "home"));

    assertThat(service.find(id).name()).isEqualTo("Better lamp");
  }
}
