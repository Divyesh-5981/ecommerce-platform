package io.github.divyesh5981.support.http;

import io.github.divyesh5981.support.error.ApiException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

/** Asks another service a question that is safe to repeat. Not for calls that change something. */
public final class ServiceCalls {

  private final CircuitBreaker circuitBreaker;
  private final RetryTemplate retry;

  ServiceCalls(CircuitBreaker circuitBreaker, RetryTemplate retry) {
    this.circuitBreaker = circuitBreaker;
    this.retry = retry;
  }

  /**
   * Any failed call means that the other service gave no usable answer, except a 4xx: that is a
   * mistake in our own request, and it is thrown as it is.
   */
  public <T> T ask(
      Supplier<T> question, Function<Throwable, ? extends ApiException> whenUnavailable) {
    try {
      return retry.invoke(() -> circuitBreaker.executeSupplier(question));
    } catch (HttpClientErrorException ourMistake) {
      throw ourMistake;
    } catch (CallNotPermittedException | RestClientException exception) {
      throw whenUnavailable.apply(exception);
    }
  }
}
