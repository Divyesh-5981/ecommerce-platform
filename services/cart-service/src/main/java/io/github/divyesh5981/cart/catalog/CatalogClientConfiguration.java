package io.github.divyesh5981.cart.catalog;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.service.registry.ImportHttpServices;

/**
 * Any failed call means that Catalog gave no usable answer, except a 4xx: that is a mistake in our
 * own request, and repeating it cannot help.
 */
@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = "catalog", types = CatalogClient.class)
class CatalogClientConfiguration {

  @Bean
  CircuitBreaker catalogCircuitBreaker(CatalogCallProperties calls) {
    return CircuitBreaker.of(
        "catalog",
        CircuitBreakerConfig.custom()
            .slidingWindowSize(20)
            .minimumNumberOfCalls(10)
            .failureRateThreshold(50)
            .waitDurationInOpenState(calls.circuitOpenFor())
            .permittedNumberOfCallsInHalfOpenState(3)
            .recordExceptions(RestClientException.class)
            .ignoreExceptions(HttpClientErrorException.class)
            .build());
  }

  @Bean
  RetryTemplate catalogRetry(CatalogCallProperties calls) {
    return new RetryTemplate(
        RetryPolicy.builder()
            .maxRetries(1)
            .delay(calls.retryDelay())
            .jitter(calls.retryDelay().dividedBy(2))
            .includes(RestClientException.class)
            .excludes(HttpClientErrorException.class)
            .build());
  }
}
