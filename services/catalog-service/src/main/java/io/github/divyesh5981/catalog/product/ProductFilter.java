package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.Category;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

/**
 * What a customer is looking for. Archived products never match.
 *
 * @param order if it is missing, the best match comes first, or the name if there is no search text
 */
record ProductFilter(
    @Nullable String text,
    @Nullable String category,
    @Nullable BigDecimal minPrice,
    @Nullable BigDecimal maxPrice,
    @Nullable ProductOrder order) {

  /** Unsorted means that the specification puts the best match first. */
  Sort sort() {
    if (order != null) {
      return order.sort();
    }
    return searchText() == null ? ProductOrder.NAME.sort() : Sort.unsorted();
  }

  /**
   * @param category the one that belongs to the name in this filter
   */
  Specification<Product> toSpecification(@Nullable Category category) {
    SearchText search = searchText();
    return (product, query, builder) -> {
      if (search != null && order == null) {
        query.orderBy(search.bestFirst(product, builder), builder.asc(product.get("id")));
      }
      var amount = product.get("price").<BigDecimal>get("amount");
      return builder.and(
          Stream.of(
                  builder.equal(product.get("status"), ProductStatus.ACTIVE),
                  search == null ? null : search.foundIn(product, builder),
                  category == null ? null : builder.equal(product.get("category"), category),
                  minPrice == null ? null : builder.greaterThanOrEqualTo(amount, minPrice),
                  maxPrice == null ? null : builder.lessThanOrEqualTo(amount, maxPrice))
              .filter(Objects::nonNull)
              .toArray(Predicate[]::new));
    };
  }

  private @Nullable SearchText searchText() {
    return text == null ? null : SearchText.of(text);
  }
}
