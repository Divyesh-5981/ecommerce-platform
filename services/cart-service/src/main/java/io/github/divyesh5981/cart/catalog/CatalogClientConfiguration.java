package io.github.divyesh5981.cart.catalog;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.service.registry.ImportHttpServices;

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
            .recordExceptions(ResourceAccessException.class, HttpServerErrorException.class)
            .build());
  }

  @Bean
  RetryTemplate catalogRetry(CatalogCallProperties calls) {
    return new RetryTemplate(
        RetryPolicy.builder()
            .maxRetries(1)
            .delay(calls.retryDelay())
            .jitter(calls.retryDelay().dividedBy(2))
            .includes(ResourceAccessException.class, HttpServerErrorException.class)
            .build());
  }
}
