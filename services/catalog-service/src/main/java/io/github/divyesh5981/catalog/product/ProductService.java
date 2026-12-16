package io.github.divyesh5981.catalog.product;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ProductService {

  private final ProductRepository products;

  ProductService(ProductRepository products) {
    this.products = products;
  }

  ProductResponse find(UUID id) {
    return ProductResponse.from(requireActive(id));
  }

  private Product requireActive(UUID id) {
    return products
        .findByIdAndStatus(id, ProductStatus.ACTIVE)
        .orElseThrow(ProductNotFoundException::new);
  }
}
