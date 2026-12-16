package io.github.divyesh5981.order.catalog;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;

interface CatalogClient {

  @GetExchange("/api/v1/products/lookup")
  List<CatalogProduct> lookup(@RequestParam Set<UUID> ids);
}
