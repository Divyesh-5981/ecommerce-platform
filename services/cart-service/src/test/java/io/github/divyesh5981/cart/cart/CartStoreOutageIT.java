package io.github.divyesh5981.cart.cart;

import static org.assertj.core.api.Assertions.assertThat;

import com.redis.testcontainers.RedisContainer;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/** Has its own property, so Spring starts a separate Redis and the other tests keep theirs. */
@IntegrationTest
@TestPropertySource(properties = "spring.application.name=cart-service-without-redis")
@DirtiesContext
class CartStoreOutageIT {

  @Autowired private RestTestClient client;
  @Autowired private RedisContainer redis;

  @Test
  void asksTheClientToTryAgainWhenRedisDisappears() {
    view().expectStatus().isOk();

    redis.stop();

    view()
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TEMPORARILY_UNAVAILABLE");

    Instant start = Instant.now();
    IntStream.range(0, 10).forEach(i -> view().expectStatus().isEqualTo(503));
    assertThat(Duration.between(start, Instant.now()))
        .as("ten requests that fail at once, instead of waiting 500 ms each")
        .isLessThan(Duration.ofSeconds(2));
  }

  private ResponseSpec view() {
    return client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles("anyone")))
        .exchange();
  }
}
