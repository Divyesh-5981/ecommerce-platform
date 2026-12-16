package io.github.divyesh5981.notification.email;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

record OrderConfirmed(UUID orderId, String contactEmail, List<Item> items, Amount total) {

  OrderConfirmed {
    Objects.requireNonNull(orderId, "orderId");
    Objects.requireNonNull(contactEmail, "contactEmail");
    Objects.requireNonNull(items, "items");
    Objects.requireNonNull(total, "total");
  }

  record Item(String name, int quantity, Amount total) {}

  record Amount(BigDecimal amount, String currency) {

    @Override
    public String toString() {
      return amount.toPlainString() + " " + currency;
    }
  }
}
