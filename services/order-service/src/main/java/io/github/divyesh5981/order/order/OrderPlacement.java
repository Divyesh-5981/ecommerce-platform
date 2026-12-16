package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.cart.CartItem;
import io.github.divyesh5981.order.cart.CustomerCart;
import io.github.divyesh5981.order.catalog.CatalogProduct;
import io.github.divyesh5981.order.catalog.CatalogProducts;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Has no transaction of its own, so no database connection waits while we ask Cart and Catalog. */
@Service
class OrderPlacement {

  private final CustomerCart cart;
  private final CatalogProducts catalog;
  private final OrderService orders;

  OrderPlacement(CustomerCart cart, CatalogProducts catalog, OrderService orders) {
    this.cart = cart;
    this.catalog = catalog;
    this.orders = orders;
  }

  /** The same key always leads to the same order, no matter how often or how fast it is sent. */
  OrderResponse place(Checkout checkout) {
    Optional<OrderResponse> placedBefore = orders.findEarlierResultOf(checkout);
    if (placedBefore.isPresent()) {
      return placedBefore.get();
    }
    PricedCart priced = priceCart();
    if (!Amount.from(priced.total()).isSameAs(checkout.expectedTotal())) {
      throw OrderRefusedException.priceChanged(priced.total());
    }
    try {
      return orders.create(checkout, priced);
    } catch (KeyAlreadyUsedException fasterRequest) {
      return orders.findEarlierResultOf(checkout).orElseThrow(() -> fasterRequest);
    }
  }

  private PricedCart priceCart() {
    List<CartItem> items = cart.items();
    if (items.isEmpty()) {
      throw OrderRefusedException.cartEmpty();
    }
    Map<UUID, CatalogProduct> products =
        catalog.find(items.stream().map(CartItem::productId).collect(Collectors.toSet()));
    return new PricedCart(
        items.stream().map(item -> price(item, products.get(item.productId()))).toList());
  }

  private static OrderItem price(CartItem item, CatalogProduct product) {
    if (product == null) {
      throw OrderRefusedException.notForSale();
    }
    Currency currency = Currency.getInstance(product.price().currency());
    return new OrderItem(
        product.id(),
        product.name(),
        item.quantity(),
        new Money(product.price().amount(), currency));
  }
}
