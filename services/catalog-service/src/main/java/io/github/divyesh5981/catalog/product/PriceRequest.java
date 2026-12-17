package io.github.divyesh5981.catalog.product;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.Currency;

@ValidPrice
record PriceRequest(
    @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal amount,
    @NotNull @Pattern(regexp = "^[A-Z]{3}$", message = "must be three capital letters")
        String currency) {

  Money toMoney() {
    return new Money(amount, Currency.getInstance(currency));
  }
}
