package io.github.divyesh5981.inventory.stock;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class StockService {

  private final StockRepository stocks;

  StockService(StockRepository stocks) {
    this.stocks = stocks;
  }

  @Transactional(readOnly = true)
  StockResponse find(UUID productId) {
    return stocks
        .findById(productId)
        .map(StockResponse::from)
        .orElseThrow(StockNotFoundException::new);
  }

  /** A product without stock is sold out, whether we know it or not. */
  @Transactional(readOnly = true)
  List<AvailabilityResponse> availabilityOf(Set<UUID> productIds) {
    Map<UUID, Integer> free =
        stocks.findAllById(productIds).stream()
            .collect(Collectors.toMap(Stock::getProductId, Stock::free));
    return productIds.stream()
        .sorted()
        .map(id -> new AvailabilityResponse(id, Availability.of(free.getOrDefault(id, 0))))
        .toList();
  }

  @Transactional
  StockResponse setOnHand(UUID productId, int onHand) {
    stocks.createIfMissing(productId);
    Stock stock = stocks.lockAll(Set.of(productId)).getFirst();
    stock.setOnHand(onHand);
    return StockResponse.from(stock);
  }
}
