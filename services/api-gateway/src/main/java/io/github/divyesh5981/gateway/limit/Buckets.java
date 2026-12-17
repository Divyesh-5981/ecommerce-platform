package io.github.divyesh5981.gateway.limit;

import io.github.divyesh5981.gateway.limit.LimitProperties.Limit;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/** One bucket of tokens for each caller, shared by all gateways. */
@Component
class Buckets {

  private static final Logger log = LoggerFactory.getLogger(Buckets.class);
  private static final RedisScript<Long> TAKE_TOKEN =
      RedisScript.of(new ClassPathResource("limits/take-token.lua"), Long.class);

  private final StringRedisTemplate redis;
  private final CircuitBreaker circuitBreaker;
  private final Counter unlimited;

  Buckets(
      StringRedisTemplate redis, CircuitBreakerRegistry circuitBreakers, MeterRegistry metrics) {
    this.redis = redis;
    this.circuitBreaker =
        circuitBreakers.circuitBreaker(
            "request-limits",
            CircuitBreakerConfig.from(circuitBreakers.getDefaultConfig())
                .recordExceptions(DataAccessException.class)
                .build());
    this.unlimited = metrics.counter("requests.unlimited");
    circuitBreaker
        .getEventPublisher()
        .onStateTransition(
            change -> log.warn("The request limits changed: {}", change.getStateTransition()));
  }

  /**
   * Connects before the first request does. The connection is made behind a lock, so with a Redis
   * that does not answer, all waiting requests would stand in a line.
   */
  @EventListener(ApplicationStartedEvent.class)
  void connect() {
    try (var connection = redis.getRequiredConnectionFactory().getConnection()) {
      connection.ping();
    } catch (DataAccessException _) {
      circuitBreaker.transitionToOpenState();
    }
  }

  /**
   * Takes a token, or says how long to wait for the next one. Without Redis nobody has to wait: a
   * shop without limits is better than no shop.
   */
  Duration take(String bucket, Limit limit) {
    try {
      return circuitBreaker.executeSupplier(() -> askRedis(bucket, limit));
    } catch (CallNotPermittedException | DataAccessException _) {
      unlimited.increment();
      return Duration.ZERO;
    }
  }

  private Duration askRedis(String bucket, Limit limit) {
    Long wait =
        redis.execute(
            TAKE_TOKEN,
            List.of(bucket),
            Integer.toString(limit.burst()),
            Double.toString(limit.millisPerRequest()));
    return Duration.ofMillis(wait);
  }
}
