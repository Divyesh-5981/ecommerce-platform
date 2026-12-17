package io.github.divyesh5981.inventory.stock;

import static io.github.divyesh5981.inventory.InventoryErrorCode.STOCK_BELOW_RESERVED;
import static io.github.divyesh5981.inventory.InventoryErrorCode.STOCK_NOT_FOUND;

import io.github.divyesh5981.inventory.FailsWith;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/stock", version = "v1")
class StockController {

  private final StockService stocks;

  StockController(StockService stocks) {
    this.stocks = stocks;
  }

  @GetMapping("/{productId}")
  @FailsWith(STOCK_NOT_FOUND)
  StockResponse find(@PathVariable UUID productId) {
    return stocks.find(productId);
  }

  @PutMapping("/{productId}")
  @FailsWith(STOCK_BELOW_RESERVED)
  StockResponse setOnHand(
      @PathVariable UUID productId, @Valid @RequestBody SetStockRequest request) {
    return stocks.setOnHand(productId, request.onHand());
  }
}
