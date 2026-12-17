package io.github.divyesh5981.gateway.limit;

import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.redis.testcontainers.RedisContainer;
import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.RedisServer;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {
      "limits.address.burst=1",
      "limits.address.per-minute=1",
      "service-calls.circuit-open-for=300ms"
    })
@AutoConfigureRestTestClient
@Import({FakeKeycloak.Setup.class, RedisServer.class})
class RequestLimitOutageIT {

  private static final WireMockServer CATALOG = start();

  @Autowired private RestTestClient client;
  @Autowired private RedisContainer redis;
  @Autowired private MeterRegistry metrics;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    properties.add("CATALOG_URL", CATALOG::baseUrl);
  }

  @AfterAll
  static void stop() {
    CATALOG.stop();
  }

  /** A frozen Redis is worse than a stopped one, because every question waits for an answer. */
  @Test
  void letsEveryonePassWhileRedisIsFrozenAndLimitsAgainAfterwards() {
    assertThat(status()).isEqualTo(HttpStatus.OK);
    assertThat(status()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

    redis.getDockerClient().pauseContainerCmd(redis.getContainerId()).exec();
    Instant start = Instant.now();
    assertThat(IntStream.range(0, 50).mapToObj(i -> status())).containsOnly(HttpStatus.OK);
    assertThat(Duration.between(start, Instant.now()))
        .as("50 requests that do not wait 100 ms each")
        .isLessThan(Duration.ofSeconds(4));
    assertThat(metrics.get("requests.unlimited").counter().count()).isEqualTo(50);

    redis.getDockerClient().unpauseContainerCmd(redis.getContainerId()).exec();
    await().until(this::status, HttpStatus.TOO_MANY_REQUESTS::equals);
  }

  private HttpStatusCode status() {
    return client.get().uri("/api/v1/products").exchange().returnResult(Void.class).getStatus();
  }

  private static WireMockServer start() {
    var server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
    server.start();
    server.stubFor(any(anyUrl()).willReturn(ok()));
    return server;
  }
}
