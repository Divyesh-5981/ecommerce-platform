package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.support.messaging.Outbox;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    Map<UUID, Stock> locked = lockStockOf(command);
    List<UUID> missing =
        command.items().stream()
            .filter(item -> !isFree(locked.get(item.productId()), item.quantity()))
            .map(ReserveStock.Item::productId)
            .toList();
    if (missing.isEmpty()) {
      command.items().forEach(item -> reserve(command.orderId(), locked, item));
      answer(command, new StockReserved(command.orderId()));
    } else {
      answer(command, new StockRejected(command.orderId(), missing));
    }
  }

  private Map<UUID, Stock> lockStockOf(ReserveStock command) {
    var productIds =
        command.items().stream().map(ReserveStock.Item::productId).collect(Collectors.toSet());
    return stocks.lockAll(productIds).stream()
        .collect(Collectors.toMap(Stock::getProductId, Function.identity()));
  }

  private static boolean isFree(Stock stock, int quantity) {
    return stock != null && stock.has(quantity);
  }

  private void reserve(UUID orderId, Map<UUID, Stock> locked, ReserveStock.Item item) {
    locked.get(item.productId()).reserve(item.quantity());
    reservations.save(new Reservation(orderId, item.productId(), item.quantity()));
  }

  private void answer(ReserveStock command, Object event) {
    outbox.add(InventoryTopics.EVENTS, command.orderId(), event);
  }
}
