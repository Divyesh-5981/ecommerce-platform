package io.github.divyesh5981.cart.catalog;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("catalog-calls")
record CatalogCallProperties(Duration retryDelay, Duration circuitOpenFor) {}
