package io.github.divyesh5981.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class SchemaIT {

  @Autowired private JdbcClient jdbc;

  @Test
  void startsWithCategories() {
    assertThat(jdbc.sql("SELECT slug FROM category").query(String.class).list())
        .contains("books", "electronics", "home", "toys");
  }

  @Test
  void refusesAPriceOfZeroEvenIfTheApplicationAllowsIt() {
    assertThatThrownBy(() -> insertProduct("SCHEMA-FREE", BigDecimal.ZERO))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_product_price_positive");
  }

  @Test
  void refusesTheSameSkuTwice() {
    insertProduct("SCHEMA-TWICE", BigDecimal.TEN);

    assertThatThrownBy(() -> insertProduct("SCHEMA-TWICE", BigDecimal.TEN))
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("uk_product_sku");
  }

  private void insertProduct(String sku, BigDecimal price) {
    jdbc.sql(
            """
            INSERT INTO product (id, sku, name, description, price_amount, price_currency, status,
                                 category_id, version, created_at, updated_at)
            SELECT uuidv7(), :sku, 'Any', '', :price, 'USD', 'ARCHIVED', id, 0, now(), now()
            FROM category WHERE slug = 'books'
            """)
        .param("sku", sku)
        .param("price", price)
        .update();
  }
}
