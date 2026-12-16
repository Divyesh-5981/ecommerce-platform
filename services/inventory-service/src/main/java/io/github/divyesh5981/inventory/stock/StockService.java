package io.github.divyesh5981.inventory.stock;

import java.util.Set;
import java.util.UUID;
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

  @Transactional
  StockResponse setOnHand(UUID productId, int onHand) {
    stocks.createIfMissing(productId);
    Stock stock = stocks.lockAll(Set.of(productId)).getFirst();
    stock.setOnHand(onHand);
    return StockResponse.from(stock);
  }
}
