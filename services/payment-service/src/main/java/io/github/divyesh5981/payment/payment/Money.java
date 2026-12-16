package io.github.divyesh5981.payment.payment;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

/** An amount that always travels with its currency. */
@Embeddable
record Money(BigDecimal amount, Currency currency) {

  Money {
    amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY);
  }

  /** 4900 for 49.00 dollars, but 49 for 49 yen, because yen has no cents. */
  long smallestUnits() {
    return amount.unscaledValue().longValueExact();
  }
}
