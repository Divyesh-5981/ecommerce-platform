package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.support.web.PageResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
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

  private static final String UNIQUE_SKU = "uk_product_sku";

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

  List<ProductResponse> lookup(Set<UUID> ids) {
    return products.findByStatusAndIdInOrderById(ProductStatus.ACTIVE, ids).stream()
        .map(ProductResponse::from)
        .toList();
  }

  @Cacheable(ProductCacheConfiguration.PRODUCTS)
  ProductResponse find(UUID id) {
    return ProductResponse.from(requireActive(id));
  }

  @Transactional
  ProductResponse create(CreateProductRequest request) {
    Product product =
        new Product(
            request.sku(),
            request.name(),
            request.description(),
            request.price().toMoney(),
            categories.requireBySlug(request.category()));
    return ProductResponse.from(insert(product));
  }

  @Transactional
  @CacheEvict(cacheNames = ProductCacheConfiguration.PRODUCTS, key = "#id")
  ProductResponse update(UUID id, UpdateProductRequest request) {
    Product product = requireActive(id);
    if (product.getVersion() != request.version()) {
      throw new OutdatedProductException(request.version(), product.getVersion());
    }
    product.describe(
        request.name(),
        request.description(),
        request.price().toMoney(),
        categories.requireBySlug(request.category()));
    // Flushing here gives the response the new version and catches an edit made since the check.
    products.flush();
    return ProductResponse.from(product);
  }

  @Transactional
  @CacheEvict(ProductCacheConfiguration.PRODUCTS)
  void archive(UUID id) {
    products.findById(id).orElseThrow(ProductNotFoundException::new).archive();
  }

  // Checking for the SKU first would leave a gap between check and insert. The constraint has none.
  private Product insert(Product product) {
    try {
      return products.saveAndFlush(product);
    } catch (DataIntegrityViolationException exception) {
      if (violatesUniqueSku(exception)) {
        throw new DuplicateSkuException(exception);
      }
      throw exception;
    }
  }

  private static boolean violatesUniqueSku(DataIntegrityViolationException exception) {
    return exception.getCause() instanceof ConstraintViolationException violation
        && UNIQUE_SKU.equals(violation.getConstraintName());
  }

  private Product requireActive(UUID id) {
    return products
        .findByIdAndStatus(id, ProductStatus.ACTIVE)
        .orElseThrow(ProductNotFoundException::new);
  }
}
