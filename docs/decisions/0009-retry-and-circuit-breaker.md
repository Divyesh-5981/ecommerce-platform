# 0009. Spring for retries, Resilience4j for the circuit breaker

**Status:** Accepted, 16 December 2026

**Chosen:** the retry support built into Spring Framework 7, and the core circuit breaker of Resilience4j 2.4.

**Also considered:** Spring Cloud Circuit Breaker, and Resilience4j for both.

**Why:** Spring can retry without an extra library, but it has no circuit breaker. Spring Cloud's wrapper adds a time limit on separate threads by default. Our HTTP client already has timeouts, so that would be a second, hidden one.

**Retry only when all three are true:**
1. The call can safely run twice.
2. The failure may be short: a timeout, a lost connection, a broken answer or a 5xx. Never a 4xx.
3. There is a limit. We allow one retry. If Catalog is struggling, three retries from every service would triple its load.

**Sources:** [Spring resilience features](https://docs.spring.io/spring-framework/reference/core/resilience.html), [Spring Cloud Circuit Breaker](https://docs.spring.io/spring-cloud-circuitbreaker/reference/spring-cloud-circuitbreaker-resilience4j/default-configuration.html)
