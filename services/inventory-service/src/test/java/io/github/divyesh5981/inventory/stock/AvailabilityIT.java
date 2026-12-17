package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class AvailabilityIT {

  @Autowired private RestTestClient client;
  @Autowired private ReservationService reservations;

  @ParameterizedTest
  @CsvSource({"0, OUT", "1, LOW", "5, LOW", "6, IN_STOCK"})
  void saysToEveryoneRoughlyHowMuchIsLeft(int onHand, String availability) {
    UUID product = new StockApi(client).newProduct(onHand);

    ask(product.toString())
        .expectStatus()
        .isOk()
        .expectBody()
        .json(
            """
            [{"productId": "%s", "availability": "%s"}]
            """
                .formatted(product, availability));
  }

  @Test
  void countsOnlyWhatNoOtherOrderHolds() {
    UUID product = new StockApi(client).newProduct(6);
    reservations.reserve(
        new ReserveStock(UUID.randomUUID(), List.of(new ReserveStock.Item(product, 6))));

    ask(product.toString()).expectBody().jsonPath("$[0].availability").isEqualTo("OUT");
  }

  @Test
  void answersForEveryProductEvenIfItNeverHadStock() {
    UUID known = new StockApi(client).newProduct(50);

    ask(known + "," + UUID.randomUUID()).expectBody().jsonPath("$.length()").isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 51})
  void refusesNoneAndTooMany(int products) {
    String ids =
        String.join(
            ",", Stream.generate(() -> UUID.randomUUID().toString()).limit(products).toList());

    ask(ids).expectStatus().isBadRequest();
  }

  private ResponseSpec ask(String ids) {
    return client.get().uri("/api/v1/availability?ids=" + ids).exchange();
  }
}
