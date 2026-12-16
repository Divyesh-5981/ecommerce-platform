package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.CategoryResponse;
import java.time.Instant;
import java.util.UUID;

record ProductResponse(
    UUID id,
    String sku,
    String name,
    String description,
    PriceResponse price,
    CategoryResponse category,
    long version,
    Instant updatedAt) {

  static ProductResponse from(Product product) {
    return new ProductResponse(
        product.getId(),
        product.getSku(),
        product.getName(),
        product.getDescription(),
        PriceResponse.from(product.getPrice()),
        CategoryResponse.from(product.getCategory()),
        product.getVersion(),
        product.getUpdatedAt());
  }
}
