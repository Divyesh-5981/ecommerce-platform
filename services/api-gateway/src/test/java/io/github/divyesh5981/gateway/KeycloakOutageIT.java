package io.github.divyesh5981.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class KeycloakOutageIT {

  private static final WireMockServer FROZEN_KEYCLOAK = start();

  @Autowired private RestTestClient client;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    properties.add("TOKEN_KEYS_URL", FROZEN_KEYCLOAK::baseUrl);
  }

  @AfterAll
  static void stop() {
    FROZEN_KEYCLOAK.stop();
  }

  /** A 401 would log every customer out, although their tokens are fine. */
  @Test
  void saysTryAgainInsteadOfRefusingTheTokenWhenItCannotGetTheKeys() {
    Instant start = Instant.now();

    client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenWithoutRoles("alice")))
        .exchange()
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TEMPORARILY_UNAVAILABLE");
    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(3));
  }

  private static WireMockServer start() {
    var server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
    server.start();
    server.stubFor(get(anyUrl()).willReturn(okJson("{\"keys\": []}").withFixedDelay(6_000)));
    return server;
  }
}
