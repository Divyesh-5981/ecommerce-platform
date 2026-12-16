package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.InventoryErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class StockNotFoundException extends ApiException {

  StockNotFoundException() {
    super(InventoryErrorCode.STOCK_NOT_FOUND, "No stock was ever set for this product");
  }
}
