package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.support.messaging.Outbox;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ReservationService {

  private final StockRepository stocks;
  private final ReservationRepository reservations;
  private final Outbox outbox;

  ReservationService(StockRepository stocks, ReservationRepository reservations, Outbox outbox) {
    this.stocks = stocks;
    this.reservations = reservations;
    this.outbox = outbox;
  }

  /** Reserves everything or nothing, and saves the answer in the same transaction. */
  @Transactional
  void reserve(ReserveStock command) {
    Map<UUID, Stock> locked = lockStock(command.items().stream().map(ReserveStock.Item::productId));
    List<UUID> missing =
        command.items().stream()
            .filter(item -> !isFree(locked.get(item.productId()), item.quantity()))
            .map(ReserveStock.Item::productId)
            .toList();
    if (missing.isEmpty()) {
      command.items().forEach(item -> reserve(command.orderId(), locked, item));
      answer(command.orderId(), new StockReserved(command.orderId()));
    } else {
      answer(command.orderId(), new StockRejected(command.orderId(), missing));
    }
  }

  /**
   * Gives everything back that the order still holds. If that is nothing, the answer is the same.
   */
  @Transactional
  void release(ReleaseStock command) {
    List<Reservation> held = reservations.findByOrderId(command.orderId());
    Map<UUID, Stock> locked = lockStock(held.stream().map(Reservation::getProductId));
    held.forEach(one -> locked.get(one.getProductId()).release(one.getQuantity()));
    reservations.deleteAll(held);
    answer(command.orderId(), new StockReleased(command.orderId()));
  }

  private Map<UUID, Stock> lockStock(Stream<UUID> productIds) {
    return stocks.lockAll(productIds.collect(Collectors.toSet())).stream()
        .collect(Collectors.toMap(Stock::getProductId, Function.identity()));
  }

  private static boolean isFree(Stock stock, int quantity) {
    return stock != null && stock.has(quantity);
  }

  private void reserve(UUID orderId, Map<UUID, Stock> locked, ReserveStock.Item item) {
    locked.get(item.productId()).reserve(item.quantity());
    reservations.save(new Reservation(orderId, item.productId(), item.quantity()));
  }

  private void answer(UUID orderId, Object event) {
    outbox.add(InventoryTopics.EVENTS, orderId, event);
  }
}
