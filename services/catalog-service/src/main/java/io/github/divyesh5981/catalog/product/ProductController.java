package io.github.divyesh5981.catalog.product;

import io.github.divyesh5981.catalog.web.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/products", version = "1")
class ProductController {

  private final ProductService products;

  ProductController(ProductService products) {
    this.products = products;
  }

  @GetMapping
  PageResponse<ProductResponse> list(
      @RequestParam(required = false) String category,
      @RequestParam(defaultValue = "0") @Min(0) @Max(1_000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return products.list(category, page, size);
  }

  @GetMapping("/{id}")
  ProductResponse find(@PathVariable UUID id) {
    return products.find(id);
  }
}
