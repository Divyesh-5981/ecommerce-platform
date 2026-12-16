package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.catalog.web.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ProductService {

  // Names repeat, so the id breaks ties. Without it a product could appear on two pages.
  private static final Sort BY_NAME = Sort.by("name", "id");

  private final ProductRepository products;
  private final CategoryService categories;

  ProductService(ProductRepository products, CategoryService categories) {
    this.products = products;
    this.categories = categories;
  }

  PageResponse<ProductResponse> list(String categorySlug, int page, int size) {
    Pageable pageable = PageRequest.of(page, size, BY_NAME);
    Page<Product> found =
        categorySlug == null
            ? products.findByStatus(ProductStatus.ACTIVE, pageable)
            : products.findByStatusAndCategory(
                ProductStatus.ACTIVE, categories.requireBySlug(categorySlug), pageable);
    return PageResponse.from(found.map(ProductResponse::from));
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
