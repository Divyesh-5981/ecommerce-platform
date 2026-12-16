package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.cart.catalog.CatalogProducts;
import io.github.divyesh5981.cart.catalog.CatalogUnavailableException;
import io.github.divyesh5981.support.security.CustomerId;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class CartService {

  private static final Logger log = LoggerFactory.getLogger(CartService.class);

  private final CartStore carts;
  private final CatalogProducts catalog;

  CartService(CartStore carts, CatalogProducts catalog) {
    this.carts = carts;
    this.catalog = catalog;
  }

  CartResponse view(CustomerId customer) {
    SortedMap<UUID, Integer> quantities = carts.quantities(customer);
    try {
      return CartResponse.withPrices(quantities, catalog.find(quantities.keySet()));
    } catch (CatalogUnavailableException exception) {
      log.warn("Showing a cart without prices: {}", exception.getCause().getMessage());
      return CartResponse.withoutPrices(quantities);
    }
  }

  List<CartItem> items(CustomerId customer) {
    return carts.quantities(customer).entrySet().stream()
        .map(entry -> new CartItem(entry.getKey(), entry.getValue()))
        .toList();
  }

  void setQuantity(CustomerId customer, UUID product, int quantity) {
    if (!carts.contains(customer, product)) {
      requireForSale(product);
    }
    if (!carts.setQuantity(customer, product, quantity)) {
      throw new CartFullException();
    }
  }

  void remove(CustomerId customer, UUID product) {
    carts.remove(customer, product);
  }

  void clear(CustomerId customer) {
    carts.clear(customer);
  }

  private void requireForSale(UUID product) {
    if (catalog.find(Set.of(product)).isEmpty()) {
      throw new ProductNotFoundException();
    }
  }
}
