package io.github.divyesh5981.support.http;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.binder.MeterBinder;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

@AutoConfiguration
@ConditionalOnClass(CircuitBreaker.class)
@EnableConfigurationProperties(ServiceCallProperties.class)
public class ServiceCallsAutoConfiguration {

  @Bean
  CircuitBreakerRegistry circuitBreakers(ServiceCallProperties calls) {
    return CircuitBreakerRegistry.of(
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
  MeterBinder circuitBreakerMetrics(CircuitBreakerRegistry circuitBreakers) {
    return TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuitBreakers);
  }

  @Bean
  ServiceCallsFactory serviceCalls(
      CircuitBreakerRegistry circuitBreakers, ServiceCallProperties calls) {
    var onceMore =
        RetryPolicy.builder()
            .maxRetries(1)
            .delay(calls.retryDelay())
            .jitter(calls.retryDelay().dividedBy(2))
            .includes(RestClientException.class)
            .excludes(HttpClientErrorException.class)
            .build();
    return new ServiceCallsFactory(circuitBreakers, new RetryTemplate(onceMore));
  }
}
