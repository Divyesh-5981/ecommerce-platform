package io.github.divyesh5981.inventory.stock;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.inventory.support.StockApi;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * Calls the service directly, because one listener handles its messages one after the other.
 * Several copies of the service do not.
 */
@IntegrationTest
class ReservationRaceIT {

  private static final int BUYERS = 8;

  @Autowired private ReservationService reservations;
  @Autowired private RestTestClient client;
  @Autowired private JdbcClient jdbc;

  private StockApi stock;

  @BeforeEach
  void openStockApi() {
    stock = new StockApi(client);
  }

  @Test
  void sellsTheLastItemOnce() throws Exception {
    UUID last = stock.newProduct(1);

    atTheSameTime(buyer -> List.of(item(last)));

    stock.expectReserved(last, 1);
    assertThat(reservationsOf(last)).isEqualTo(1);
  }

  @Test
  void neverDeadlocksWhenOrdersListTheSameProductsInOppositeOrder() throws Exception {
    for (int round = 0; round < 10; round++) {
      UUID lamp = stock.newProduct(BUYERS);
      UUID chair = stock.newProduct(BUYERS);

      atTheSameTime(buyer ->
          buyer % 2 == 0 ? List.of(item(lamp), item(chair)) : List.of(item(chair), item(lamp)));

      stock.expectReserved(lamp, BUYERS);
      stock.expectReserved(chair, BUYERS);
    }
  }

  private interface Basket {
    List<ReserveStock.Item> of(int buyer);
  }

  private void atTheSameTime(Basket basket) throws Exception {
    var start = new CyclicBarrier(BUYERS);
    try (var threads = Executors.newFixedThreadPool(BUYERS)) {
      List<Callable<Void>> orders = new ArrayList<>();
      IntStream.range(0, BUYERS)
          .forEach(buyer ->
              orders.add(() -> {
                start.await();
                reservations.reserve(new ReserveStock(UUID.randomUUID(), basket.of(buyer)));
                return null;
              }));
      for (Future<Void> order : threads.invokeAll(orders)) {
        order.get();
      }
    }
  }

  private long reservationsOf(UUID product) {
    return jdbc.sql("SELECT count(*) FROM reservation WHERE product_id = ?")
        .param(product)
        .query(Long.class)
        .single();
  }

  private static ReserveStock.Item item(UUID product) {
    return new ReserveStock.Item(product, 1);
  }
}
