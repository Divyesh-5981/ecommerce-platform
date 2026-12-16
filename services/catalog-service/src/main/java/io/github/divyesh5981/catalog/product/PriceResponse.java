package io.github.divyesh5981.catalog.product;

import java.math.BigDecimal;

record PriceResponse(BigDecimal amount, String currency) {

  static PriceResponse from(Money money) {
    return new PriceResponse(money.amount(), money.currency().getCurrencyCode());
  }
}
