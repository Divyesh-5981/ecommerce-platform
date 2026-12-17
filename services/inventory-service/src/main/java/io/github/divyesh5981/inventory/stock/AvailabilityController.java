package io.github.divyesh5981.inventory.stock;

import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/availability", version = "v1")
class AvailabilityController {

  private final StockService stocks;

  AvailabilityController(StockService stocks) {
    this.stocks = stocks;
  }

  /** Only a hint for the customer. Whether an order gets its items is decided by the order. */
  @GetMapping
  List<AvailabilityResponse> find(@RequestParam @Size(min = 1, max = 50) Set<UUID> ids) {
    return stocks.availabilityOf(ids);
  }
}
