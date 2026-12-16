package io.github.divyesh5981.inventory.stock;

import java.util.UUID;

record StockResponse(UUID productId, int onHand, int reserved, int free) {

  static StockResponse from(Stock stock) {
    return new StockResponse(
        stock.getProductId(), stock.getOnHand(), stock.getReserved(), stock.free());
  }
}
