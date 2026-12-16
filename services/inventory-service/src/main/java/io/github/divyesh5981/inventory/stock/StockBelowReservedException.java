package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.InventoryErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class StockBelowReservedException extends ApiException {

  StockBelowReservedException(int reserved) {
    super(
        InventoryErrorCode.STOCK_BELOW_RESERVED,
        "Orders already hold " + reserved + " of this product");
  }
}
