package io.github.divyesh5981.payment.payment;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

/** Sent by Order when the stock is reserved. */
record TakePayment(UUID orderId, Amount total, String paymentMethod) {

  TakePayment {
    Objects.requireNonNull(orderId, "orderId");
    Objects.requireNonNull(paymentMethod, "paymentMethod");
    if (total.amount().signum() <= 0) {
      throw new IllegalArgumentException("Cannot take " + total);
    }
    total.asMoney();
  }

  record Amount(BigDecimal amount, String currency) {

    Money asMoney() {
      return new Money(amount, Currency.getInstance(currency));
    }
  }
}
