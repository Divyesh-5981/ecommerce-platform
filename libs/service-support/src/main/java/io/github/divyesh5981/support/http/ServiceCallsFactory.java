package io.github.divyesh5981.support.http;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.core.retry.RetryTemplate;

/** Each service gets its own circuit breaker, so a broken one does not block the others. */
public final class ServiceCallsFactory {

  private final CircuitBreakerRegistry circuitBreakers;
  private final RetryTemplate retry;

  ServiceCallsFactory(CircuitBreakerRegistry circuitBreakers, RetryTemplate retry) {
    this.circuitBreakers = circuitBreakers;
    this.retry = retry;
  }

  public ServiceCalls to(String service) {
    return new ServiceCalls(circuitBreakers.circuitBreaker(service), retry);
  }
}
