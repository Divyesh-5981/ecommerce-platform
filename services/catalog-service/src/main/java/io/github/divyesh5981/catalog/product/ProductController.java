package io.github.divyesh5981.catalog.product;

import static io.github.divyesh5981.catalog.CatalogErrorCode.DUPLICATE_SKU;
import static io.github.divyesh5981.catalog.CatalogErrorCode.PRODUCT_NOT_FOUND;
import static io.github.divyesh5981.catalog.CatalogErrorCode.UNKNOWN_CATEGORY;

import io.github.divyesh5981.catalog.FailsWith;
import io.github.divyesh5981.support.web.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/products", version = "v1")
class ProductController {

  private final ProductService products;

  ProductController(ProductService products) {
    this.products = products;
  }

  /** The price limits compare plain numbers, so they only help if all prices use one currency. */
  @GetMapping
  @FailsWith(UNKNOWN_CATEGORY)
  PageResponse<ProductResponse> list(
      @RequestParam(required = false) @Size(max = 100) String q,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) @PositiveOrZero BigDecimal minPrice,
      @RequestParam(required = false) @PositiveOrZero BigDecimal maxPrice,
      @RequestParam(required = false) ProductOrder sort,
      @RequestParam(defaultValue = "0") @Min(0) @Max(1_000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    var filter = new ProductFilter(q, category, minPrice, maxPrice, sort);
    return products.list(filter, page, size);
  }

  /**
   * Leaves out products that do not exist or are archived, so the caller can see what is missing.
   */
  @GetMapping("/lookup")
  List<ProductResponse> lookup(@RequestParam @Size(min = 1, max = 50) Set<UUID> ids) {
    return products.lookup(ids);
  }

  @GetMapping("/{id}")
  @FailsWith(PRODUCT_NOT_FOUND)
  ProductResponse find(@PathVariable UUID id) {
    return products.find(id);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @FailsWith({UNKNOWN_CATEGORY, DUPLICATE_SKU})
  ResponseEntity<ProductResponse> create(
      @Valid @RequestBody CreateProductRequest request, HttpServletRequest http) {
    ProductResponse created = products.create(request);
    URI location = URI.create(http.getRequestURI() + "/" + created.id());
    return ResponseEntity.created(location).body(created);
  }

  @PutMapping("/{id}")
  @FailsWith({PRODUCT_NOT_FOUND, UNKNOWN_CATEGORY})
  ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
    return products.update(id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @FailsWith(PRODUCT_NOT_FOUND)
  void archive(@PathVariable UUID id) {
    products.archive(id);
  }
}
