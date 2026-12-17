package io.github.divyesh5981.order.support;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/** Plays Cart and Catalog over real HTTP. Cart only answers a request that carries a token. */
public class FakeShop {

  private static final String CART = "/api/v1/cart/items";
  private static final String CATALOG = "/api/v1/products/lookup";

  private final WireMockServer server =
      new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());

  public void reset() {
    server.resetAll();
  }

  public void cartOf(String token, String... items) {
    server.stubFor(
        get(urlPathEqualTo(CART))
            .withHeader("Authorization", equalTo("Bearer " + token))
            .willReturn(okJson("[" + String.join(",", items) + "]")));
  }

  /** Sends our real requests on, so that Pact can check them and answer as the contract says. */
  public void forwardTo(String address) {
    server.resetAll();
    server.stubFor(any(anyUrl()).willReturn(aResponse().proxiedFrom(address)));
  }

  public void cartIsDown() {
    server.stubFor(get(urlPathEqualTo(CART)).willReturn(aResponse().withStatus(503)));
  }

  public void catalogSells(String... products) {
    server.stubFor(
        get(urlPathEqualTo(CATALOG)).willReturn(okJson("[" + String.join(",", products) + "]")));
  }

  public void catalogIsDown() {
    server.stubFor(get(urlPathEqualTo(CATALOG)).willReturn(aResponse().withStatus(503)));
  }

  public boolean catalogSawAToken() {
    return server.findAll(getRequestedFor(urlPathEqualTo(CATALOG))).stream()
        .anyMatch(request -> request.containsHeader("Authorization"));
  }

  public static String item(UUID product, int quantity) {
    return "{\"productId\": \"" + product + "\", \"quantity\": " + quantity + "}";
  }

  public static String product(UUID id, String name, String amount, String currency) {
    return """
    {"id": "%s", "sku": "ANY", "name": "%s", "price": {"amount": %s, "currency": "%s"}}
    """
        .formatted(id, name, amount, currency);
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Setup {

    @Bean(destroyMethod = "stop")
    FakeShop fakeShop() {
      FakeShop shop = new FakeShop();
      shop.server.start();
      return shop;
    }

    @Bean
    DynamicPropertyRegistrar shopAddresses(FakeShop shop) {
      return properties -> {
        properties.add("CART_URL", shop.server::baseUrl);
        properties.add("CATALOG_URL", shop.server::baseUrl);
      };
    }
  }

  void stop() {
    server.stop();
  }
}
