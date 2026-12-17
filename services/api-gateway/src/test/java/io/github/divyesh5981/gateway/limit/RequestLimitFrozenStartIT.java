package io.github.divyesh5981.gateway.limit;

import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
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

/** The first connection is made behind a lock, so waiting requests would stand in a line. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(FakeKeycloak.Setup.class)
class RequestLimitFrozenStartIT {

  private static final WireMockServer CATALOG =
      new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
  private static final ServerSocket REDIS_THAT_NEVER_ANSWERS = open();

  @Autowired private RestTestClient client;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    CATALOG.start();
    CATALOG.stubFor(any(anyUrl()).willReturn(ok()));
    properties.add("CATALOG_URL", CATALOG::baseUrl);
    properties.add("LIMITS_REDIS_PORT", REDIS_THAT_NEVER_ANSWERS::getLocalPort);
  }

  @AfterAll
  static void stop() throws IOException {
    CATALOG.stop();
    REDIS_THAT_NEVER_ANSWERS.close();
  }

  @Test
  void doesNotLetTheFirstRequestsWaitForEachOther() throws Exception {
    int requests = 40;
    var start = new CyclicBarrier(requests);
    Callable<HttpStatusCode> request =
        () -> {
          start.await();
          return client
              .get()
              .uri("/api/v1/products")
              .exchange()
              .returnResult(Void.class)
              .getStatus();
        };
    Instant began = Instant.now();

    try (var threads = Executors.newFixedThreadPool(requests)) {
      assertThat(
              threads.invokeAll(Stream.generate(() -> request).limit(requests).toList()).stream()
                  .map(Future::resultNow))
          .containsOnly(HttpStatus.OK);
    }

    assertThat(Duration.between(began, Instant.now())).isLessThan(Duration.ofSeconds(1));
  }

  private static ServerSocket open() {
    try {
      return new ServerSocket(0, 100, InetAddress.getLoopbackAddress());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }
}
