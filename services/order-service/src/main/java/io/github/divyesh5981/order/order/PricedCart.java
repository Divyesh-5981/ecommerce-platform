package io.github.divyesh5981.order.order;

import java.util.List;

/** What the customer is about to buy, at today's prices. Never empty, and in one currency. */
record PricedCart(List<OrderItem> items) {

  PricedCart {
    if (items.isEmpty()) {
      throw OrderRefusedException.cartEmpty();
    }
    if (items.stream().map(item -> item.price().currency()).distinct().count() > 1) {
      throw OrderRefusedException.mixedCurrencies();
    }
  }

  Money total() {
    return items.stream().map(OrderItem::total).reduce(Money::plus).orElseThrow();
  }
}
