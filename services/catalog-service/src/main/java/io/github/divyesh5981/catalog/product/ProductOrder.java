package io.github.divyesh5981.catalog.product;

import org.springframework.data.domain.Sort;

/** The id breaks ties. Without it, a product could appear on two pages. */
enum ProductOrder {
  NAME(Sort.by("name", "id")),
  PRICE_LOW_FIRST(Sort.by("price.amount", "id")),
  PRICE_HIGH_FIRST(Sort.by("price.amount", "id").descending()),
  // Our ids begin with the time of their creation.
  NEWEST(Sort.by("id").descending());

  private final Sort sort;

  ProductOrder(Sort sort) {
    this.sort = sort;
  }

  Sort sort() {
    return sort;
  }
}
