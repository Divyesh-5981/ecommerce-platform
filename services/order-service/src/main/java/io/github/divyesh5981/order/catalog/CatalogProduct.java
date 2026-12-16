package io.github.divyesh5981.order.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** Only what an order needs. Catalog may add fields without breaking us. */
public record CatalogProduct(UUID id, String name, Price price) {

  public record Price(BigDecimal amount, String currency) {}
}
