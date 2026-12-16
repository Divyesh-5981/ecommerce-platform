package io.github.divyesh5981.cart.catalog;

import io.github.divyesh5981.support.http.ServiceCalls;
import io.github.divyesh5981.support.http.ServiceCallsFactory;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CatalogProducts {

  private final CatalogClient client;
  private final ServiceCalls catalog;

  CatalogProducts(CatalogClient client, ServiceCallsFactory calls) {
    this.client = client;
    this.catalog = calls.to("catalog");
  }

  /**
   * Products that are not for sale are missing from the result.
   *
   * @throws CatalogUnavailableException if Catalog gives no usable answer in time
   */
  public Map<UUID, CatalogProduct> find(Set<UUID> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    return catalog.ask(() -> client.lookup(ids), CatalogUnavailableException::new).stream()
        .collect(Collectors.toMap(CatalogProduct::id, Function.identity()));
  }
}
