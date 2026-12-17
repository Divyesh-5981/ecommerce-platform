package io.github.divyesh5981.order.order;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/** How money looks in requests and answers. */
record Amount(
    @NotNull @Positive @Digits(integer = 15, fraction = 4) BigDecimal amount,
    @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be three capital letters")
        String currency) {

  /** 49 and 49.00 are the same amount, which equals() would deny. */
  boolean isSameAs(Amount other) {
    return amount.compareTo(other.amount) == 0 && currency.equals(other.currency);
  }

  static Amount from(Money money) {
    return new Amount(money.amount(), money.currency().getCurrencyCode());
  }
}
