package io.github.divyesh5981.gateway.limit;

import io.github.divyesh5981.gateway.limit.LimitProperties.Limit;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Runs after the token was checked, so nobody can use up the requests of somebody else. */
@Component
class RequestLimiter implements HandlerInterceptor {

  private static final RequestMatcher NEW_ORDER =
      PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/api/*/orders");

  private final Buckets buckets;
  private final CallerAddress addresses;
  private final Rule customer;
  private final Rule orders;
  private final Rule address;

  RequestLimiter(
      Buckets buckets, CallerAddress addresses, LimitProperties limits, MeterRegistry metrics) {
    this.buckets = buckets;
    this.addresses = addresses;
    this.customer = Rule.of("customer", limits.customer(), metrics);
    this.orders = Rule.of("orders", limits.orders(), metrics);
    this.address = Rule.of("address", limits.address(), metrics);
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    Principal caller = request.getUserPrincipal();
    if (caller == null) {
      apply(address, AddressGroup.of(addresses.of(request)), response);
      return true;
    }
    apply(customer, caller.getName(), response);
    if (NEW_ORDER.matches(request)) {
      apply(orders, caller.getName(), response);
    }
    return true;
  }

  private void apply(Rule rule, String caller, HttpServletResponse response) {
    Duration wait = buckets.take("limit:" + rule.name() + ":" + caller, rule.limit());
    if (wait.isPositive()) {
      rule.refused().increment();
      long seconds = wait.plusMillis(999).toSeconds();
      response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
      throw new TooManyRequestsException(seconds);
    }
  }

  private record Rule(String name, Limit limit, Counter refused) {

    static Rule of(String name, Limit limit, MeterRegistry metrics) {
      return new Rule(name, limit, metrics.counter("requests.refused", "limit", name));
    }
  }
}
