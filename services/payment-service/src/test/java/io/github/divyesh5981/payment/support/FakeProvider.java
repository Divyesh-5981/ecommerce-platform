package io.github.divyesh5981.payment.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/**
 * The same pretend provider that Compose runs. A test can add trouble for one payment method, so
 * tests do not disturb each other.
 */
public class FakeProvider {

  private static final String CHARGES = "/v1/charges";

  private final WireMockServer server =
      new WireMockServer(
          WireMockConfiguration.wireMockConfig()
              .dynamicPort()
              // It breaks off requests with a body when HTTP/2 starts without encryption.
              .http2PlainDisabled(true)
              .usingFilesUnderDirectory("../../docker/payment-provider"));

  /** Returns a payment method that gets these answers one after the other, and then works. */
  public String cardWithTrouble(ResponseDefinitionBuilder... troubles) {
    String card = "pm_" + UUID.randomUUID();
    String state = Scenario.STARTED;
    for (int i = 0; i < troubles.length; i++) {
      String next = "after trouble " + (i + 1);
      answer(card, state, troubles[i], next);
      state = next;
    }
    answer(card, state, works(), state);
    return card;
  }

  public String cardThatAlwaysGets(ResponseDefinitionBuilder trouble) {
    String card = "pm_" + UUID.randomUUID();
    answer(card, Scenario.STARTED, trouble, Scenario.STARTED);
    return card;
  }

  public static ResponseDefinitionBuilder works() {
    return aResponse()
        .withStatus(201)
        .withHeader("Content-Type", "application/json")
        .withBody("{\"id\": \"ch_1\"}");
  }

  public List<LoggedRequest> chargesWith(String card) {
    return server.findAll(
        postRequestedFor(urlPathEqualTo(CHARGES))
            .withRequestBody(matchingJsonPath("$.paymentMethod", equalTo(card))));
  }

  private void answer(String card, String state, ResponseDefinitionBuilder answer, String next) {
    server.stubFor(
        post(urlPathEqualTo(CHARGES))
            .atPriority(1)
            .withRequestBody(matchingJsonPath("$.paymentMethod", equalTo(card)))
            .inScenario(card)
            .whenScenarioStateIs(state)
            .willReturn(answer)
            .willSetStateTo(next));
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Setup {

    @Bean(destroyMethod = "stop")
    FakeProvider fakeProvider() {
      FakeProvider provider = new FakeProvider();
      provider.server.start();
      return provider;
    }

    @Bean
    DynamicPropertyRegistrar providerAddress(FakeProvider provider) {
      return properties -> properties.add("PAYMENT_PROVIDER_URL", provider.server::baseUrl);
    }
  }

  void stop() {
    server.stop();
  }
}
