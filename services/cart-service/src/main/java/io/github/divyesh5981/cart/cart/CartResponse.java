package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.cart.catalog.CatalogProduct;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** Totals are kept per currency, because amounts in different currencies cannot be added. */
record CartResponse(List<Item> items, List<Amount> totals, boolean pricesAvailable) {

  enum Availability {
    FOR_SALE,
    NOT_FOR_SALE,
    UNKNOWN
  }

  record Amount(BigDecimal amount, String currency) {}

  /** Name, price and total are null unless the product is for sale. */
  record Item(
      UUID productId,
      int quantity,
      Availability availability,
      @Nullable String name,
      @Nullable Amount price,
      @Nullable Amount total) {

    private static Item forSale(CatalogProduct product, int quantity) {
      BigDecimal price = product.price().amount();
      String currency = product.price().currency();
      return new Item(
          product.id(),
          quantity,
          Availability.FOR_SALE,
          product.name(),
          new Amount(price, currency),
          new Amount(price.multiply(BigDecimal.valueOf(quantity)), currency));
    }

    private static Item withoutDetails(UUID productId, int quantity, Availability availability) {
      return new Item(productId, quantity, availability, null, null, null);
    }
  }

  static CartResponse withPrices(
      SortedMap<UUID, Integer> quantities, Map<UUID, CatalogProduct> products) {
    List<Item> items =
        quantities.entrySet().stream()
            .map(entry -> item(entry.getKey(), entry.getValue(), products.get(entry.getKey())))
            .toList();
    return new CartResponse(items, totals(items), true);
  }

  static CartResponse withoutPrices(SortedMap<UUID, Integer> quantities) {
    List<Item> items =
        quantities.entrySet().stream()
            .map(entry ->
                Item.withoutDetails(entry.getKey(), entry.getValue(), Availability.UNKNOWN))
            .toList();
    return new CartResponse(items, List.of(), false);
  }

  private static Item item(UUID productId, int quantity, CatalogProduct product) {
    return product == null
        ? Item.withoutDetails(productId, quantity, Availability.NOT_FOR_SALE)
        : Item.forSale(product, quantity);
  }

  private static List<Amount> totals(List<Item> items) {
    return items.stream()
        .map(Item::total)
        .filter(Objects::nonNull)
        .collect(
            Collectors.groupingBy(
                Amount::currency,
                TreeMap::new,
                Collectors.reducing(BigDecimal.ZERO, Amount::amount, BigDecimal::add)))
        .entrySet()
        .stream()
        .map(total -> new Amount(total.getValue(), total.getKey()))
        .toList();
  }
}
