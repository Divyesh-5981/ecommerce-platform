package io.github.divyesh5981.catalog.product;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Optional;

/** An amount that always travels with its currency. 5 USD and 5.00 USD are equal. */
@Embeddable
record Money(BigDecimal amount, Currency currency) {

  Money {
    if (!fits(amount, currency)) {
      throw new IllegalArgumentException(amount + " is not a valid amount of " + currency);
    }
    amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY);
  }

  static boolean fits(BigDecimal amount, Currency currency) {
    return amount.stripTrailingZeros().scale() <= currency.getDefaultFractionDigits();
  }

  /** Empty for unknown codes, and for codes such as XAU (gold) that have no decimal places. */
  static Optional<Currency> currency(String code) {
    return Currency.getAvailableCurrencies().stream()
        .filter(currency -> currency.getCurrencyCode().equals(code))
        .filter(currency -> currency.getDefaultFractionDigits() >= 0)
        .findFirst();
  }
}
