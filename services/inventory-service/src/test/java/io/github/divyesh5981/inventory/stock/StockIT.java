package io.github.divyesh5981.inventory.stock;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class StockIT {

  @Autowired private RestTestClient client;
  @Autowired private ReservationService reservations;
  @Autowired private JdbcClient jdbc;

  private StockApi stock;

  @BeforeEach
  void openStockApi() {
    stock = new StockApi(client);
  }

  @Test
  void setsAndChangesTheLevel() {
    UUID product = stock.newProduct(5);

    stock
        .set(product, 8)
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            {"productId": "%s", "onHand": 8, "reserved": 0, "free": 8}
            """
                .formatted(product));
    stock.get(product).expectStatus().isOk().expectBody().jsonPath("$.onHand").isEqualTo(8);
  }

  @Test
  void doesNotKnowAProductWithoutStock() {
    stock
        .get(UUID.randomUUID())
        .expectStatus()
        .isNotFound()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("STOCK_NOT_FOUND");
  }

  @Test
  void refusesALevelBelowWhatOrdersHold() {
    UUID product = stock.newProduct(5);
    reservations.reserve(
        new ReserveStock(UUID.randomUUID(), List.of(new ReserveStock.Item(product, 3))));

    stock
        .set(product, 2)
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("STOCK_BELOW_RESERVED");
    stock.set(product, 3).expectStatus().isOk().expectBody().jsonPath("$.free").isEqualTo(0);
  }

  @ParameterizedTest
  @ValueSource(strings = {"-1", "1000001", "null"})
  void refusesALevelThatMakesNoSense(String onHand) {
    stock
        .set(UUID.randomUUID(), onHand)
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("VALIDATION_FAILED");
  }

  @Test
  void theDatabaseRefusesToSellTooMuchEvenIfTheApplicationAllowsIt() {
    UUID product = stock.newProduct(1);

    assertThatThrownBy(() ->
            jdbc.sql("UPDATE stock SET reserved = 2 WHERE product_id = ?").param(product).update())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_stock_never_oversold");
  }
}
