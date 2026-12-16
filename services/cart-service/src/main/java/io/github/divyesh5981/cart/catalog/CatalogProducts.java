package io.github.divyesh5981.cart.catalog;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@Component
public class CatalogProducts {

  private final CatalogClient client;
  private final CircuitBreaker circuitBreaker;
  private final RetryTemplate retry;

  CatalogProducts(CatalogClient client, CircuitBreaker circuitBreaker, RetryTemplate retry) {
    this.client = client;
    this.circuitBreaker = circuitBreaker;
    this.retry = retry;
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
    try {
      return retry.invoke(() -> circuitBreaker.executeSupplier(() -> client.lookup(ids))).stream()
          .collect(Collectors.toMap(CatalogProduct::id, Function.identity()));
    } catch (CallNotPermittedException
        | ResourceAccessException
        | HttpServerErrorException exception) {
      throw new CatalogUnavailableException(exception);
    }
  }
}
