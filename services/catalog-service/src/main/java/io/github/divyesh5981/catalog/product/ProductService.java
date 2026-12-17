package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.category.Category;
import io.github.divyesh5981.catalog.category.CategoryService;
import io.github.divyesh5981.support.web.PageResponse;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ProductService {

  private static final String UNIQUE_SKU = "uk_product_sku";

  private final ProductRepository products;
  private final CategoryService categories;

  ProductService(ProductRepository products, CategoryService categories) {
    this.products = products;
    this.categories = categories;
  }

  PageResponse<ProductResponse> list(ProductFilter filter, int page, int size) {
    Category category =
        filter.category() == null ? null : categories.requireBySlug(filter.category());
    return PageResponse.from(
        products
            .findAll(filter.toSpecification(category), PageRequest.of(page, size, filter.sort()))
            .map(ProductResponse::from));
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
