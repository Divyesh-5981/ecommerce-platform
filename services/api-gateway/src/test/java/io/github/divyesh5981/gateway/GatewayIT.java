package io.github.divyesh5981.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;
import io.github.divyesh5981.support.test.FakeKeycloak;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = "spring.http.clients.read-timeout=300ms")
@AutoConfigureRestTestClient
@Import(FakeKeycloak.Setup.class)
class GatewayIT {

  private static final WireMockServer CATALOG = start();
  private static final WireMockServer CART = start();
  private static final WireMockServer INVENTORY = start();
  private static final WireMockServer ORDER = start();

  @Autowired private RestTestClient client;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    properties.add("CATALOG_URL", CATALOG::baseUrl);
    properties.add("CART_URL", CART::baseUrl);
    properties.add("INVENTORY_URL", INVENTORY::baseUrl);
    properties.add("ORDER_URL", ORDER::baseUrl);
  }

  @AfterAll
  static void stop() {
    CATALOG.stop();
    CART.stop();
    INVENTORY.stop();
    ORDER.stop();
  }

  @BeforeEach
  void answerFromEveryService() {
    CATALOG.resetAll();
    CART.resetAll();
    INVENTORY.resetAll();
    ORDER.resetAll();
    CATALOG.stubFor(get(anyUrl()).willReturn(okJson("{\"from\": \"catalog\"}")));
    CART.stubFor(get(anyUrl()).willReturn(okJson("{\"from\": \"cart\"}")));
    INVENTORY.stubFor(get(anyUrl()).willReturn(okJson("{\"from\": \"inventory\"}")));
    ORDER.stubFor(get(anyUrl()).willReturn(okJson("{\"from\": \"order\"}")));
  }

  @Test
  void startsItsOwnTraceAndIgnoresTheOneOfAStranger() {
    client
        .get()
        .uri("/api/v1/products")
        .header("traceparent", "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01")
        .exchange()
        .expectStatus()
        .isOk();

    assertThat(CATALOG.findAll(getRequestedFor(anyUrl())).getFirst().header("traceparent").values())
        .singleElement()
        .asString()
        .matches("00-[0-9a-f]{32}-[0-9a-f]{16}-0[13]")
        .doesNotContain("4bf92f3577b34da6a3ce929d0e0e4736");
  }

  @ParameterizedTest
  @CsvSource({
    "/api/v1/products, catalog",
    "/api/v1/products/42, catalog",
    "/api/v2/categories, catalog",
    "/docs/catalog, catalog",
    "/api/v1/cart, cart",
    "/api/v1/cart/items/42, cart",
    "/docs/cart, cart",
    "/api/v1/stock/42, inventory",
    "/api/v1/availability?ids=42, inventory",
    "/docs/inventory, inventory",
    "/api/v1/orders, order",
    "/api/v1/orders/42, order",
    "/docs/order, order"
  })
  void sendsEachPathToItsService(String path, String service) {
    client.get().uri(path).exchange().expectBody().jsonPath("$.from").isEqualTo(service);
  }

  @Test
  void passesTheTokenAndTheQueryOn() {
    String token = FakeKeycloak.tokenWithoutRoles("alice");

    client
        .get()
        .uri("/api/v1/products?category=home&page=2")
        .headers(headers -> headers.setBearerAuth(token))
        .exchange()
        .expectStatus()
        .isOk();

    CATALOG.verify(
        getRequestedFor(urlEqualTo("/api/v1/products?category=home&page=2"))
            .withHeader("Authorization", equalTo("Bearer " + token)));
  }

  @Test
  void stopsAForgedTokenBeforeItReachesAService() {
    client
        .get()
        .uri("/api/v1/cart")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.forgedToken("alice")))
        .exchange()
        .expectStatus()
        .isUnauthorized();

    assertThat(CART.getAllServeEvents()).isEmpty();
  }

  @Test
  void passesAnErrorFromAServiceOnUnchanged() {
    CART.stubFor(
        get(anyUrl())
            .willReturn(
                aResponse()
                    .withStatus(409)
                    .withHeader("Content-Type", "application/problem+json")
                    .withBody("{\"code\": \"CART_FULL\"}")));

    client
        .get()
        .uri("/api/v1/cart")
        .exchange()
        .expectStatus()
        .isEqualTo(409)
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("CART_FULL");
  }

  @Test
  void leavesFollowingARedirectToTheClient() {
    CATALOG.stubFor(
        get(anyUrl()).willReturn(aResponse().withStatus(302).withHeader("Location", "/elsewhere")));

    client
        .get()
        .uri("/api/v1/products")
        .exchange()
        .expectStatus()
        .isFound()
        .expectHeader()
        .valueEquals("Location", "/elsewhere");
  }

  @Test
  void answers503WhenAServiceIsTooSlow() {
    CATALOG.stubFor(get(anyUrl()).willReturn(okJson("{}").withFixedDelay(3_000)));

    expectTemporarilyUnavailable();
  }

  @Test
  void answers503WhenAServiceDropsTheConnection() {
    CATALOG.stubFor(
        get(anyUrl()).willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

    expectTemporarilyUnavailable();
  }

  @ParameterizedTest
  @CsvSource({
    "/api/v1/nothing-here, 404",
    "/actuator/env, 401",
    "/actuator/prometheus, 404",
    "/readyz, 200"
  })
  void doesNotForwardWhatItDoesNotKnow(String path, int status) {
    client.get().uri(path).exchange().expectStatus().isEqualTo(status);

    assertThat(CATALOG.getAllServeEvents()).isEmpty();
    assertThat(CART.getAllServeEvents()).isEmpty();
  }

  private void expectTemporarilyUnavailable() {
    client
        .get()
        .uri("/api/v1/products")
        .exchange()
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TEMPORARILY_UNAVAILABLE");
  }

  private static WireMockServer start() {
    var server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
    server.start();
    return server;
  }
}
