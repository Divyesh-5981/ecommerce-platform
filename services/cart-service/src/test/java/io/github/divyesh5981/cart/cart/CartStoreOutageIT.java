package io.github.divyesh5981.cart.cart;

import com.redis.testcontainers.RedisContainer;
import io.github.divyesh5981.cart.support.IntegrationTest;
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
  }

  private ResponseSpec view() {
    return client.get().uri("/api/v1/cart").header("X-Customer-Id", "anyone").exchange();
  }
}
