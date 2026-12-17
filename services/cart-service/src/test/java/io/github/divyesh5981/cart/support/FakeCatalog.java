package io.github.divyesh5981.cart.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.time.Duration;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/** Plays the Catalog service over real HTTP, so timeouts and broken answers are real too. */
public class FakeCatalog {

  private static final String LOOKUP = "/api/v1/products/lookup";

  private final WireMockServer server =
      new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

  public void sells(String... products) {
    server.resetAll();
    server.stubFor(
        get(urlPathEqualTo(LOOKUP)).willReturn(okJson("[" + String.join(",", products) + "]")));
  }

  /** Sends our real requests on, so that Pact can check them and answer as the contract says. */
  public void forwardTo(String address) {
    server.resetAll();
    server.stubFor(any(anyUrl()).willReturn(aResponse().proxiedFrom(address)));
  }

  public void answersWith(int status) {
    alwaysReturns(aResponse().withStatus(status));
  }

  public void answersAfter(Duration delay) {
    alwaysReturns(okJson("[]").withFixedDelay(Math.toIntExact(delay.toMillis())));
  }

  /** Sends a small piece every 500 ms, so no single wait is long but the whole answer is. */
  public void answersDropByDrop(String product) {
    alwaysReturns(okJson("[" + product + "]").withChunkedDribbleDelay(10, 5_000));
  }

  public void answersWithSomethingUnreadable() {
    alwaysReturns(okJson("[{"));
  }

  public void breaksTheConnectionHalfway() {
    alwaysReturns(aResponse().withFault(Fault.MALFORMED_RESPONSE_CHUNK));
  }

  public void failsOnceAndThenSells(String product) {
    server.resetAll();
    server.stubFor(
        get(urlPathEqualTo(LOOKUP))
            .inScenario("recovery")
            .whenScenarioStateIs(Scenario.STARTED)
            .willReturn(aResponse().withStatus(503))
            .willSetStateTo("recovered"));
    server.stubFor(
        get(urlPathEqualTo(LOOKUP))
            .inScenario("recovery")
            .whenScenarioStateIs("recovered")
            .willReturn(okJson("[" + product + "]")));
  }

  public int requestCount() {
    return server.findAll(getRequestedFor(urlPathEqualTo(LOOKUP))).size();
  }

  public static String product(UUID id, String name, String amount, String currency) {
    return """
    {"id": "%s", "sku": "ANY", "name": "%s", "price": {"amount": %s, "currency": "%s"}, "version": 3}
    """
        .formatted(id, name, amount, currency);
  }

  private void alwaysReturns(ResponseDefinitionBuilder response) {
    server.resetAll();
    server.stubFor(get(urlPathEqualTo(LOOKUP)).willReturn(response));
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Setup {

    @Bean(destroyMethod = "stop")
    FakeCatalog fakeCatalog() {
      FakeCatalog catalog = new FakeCatalog();
      catalog.server.start();
      return catalog;
    }

    @Bean
    DynamicPropertyRegistrar catalogAddress(FakeCatalog catalog) {
      return properties ->
          properties.add("spring.http.serviceclient.catalog.base-url", catalog.server::baseUrl);
    }
  }

  void stop() {
    server.stop();
  }
}
