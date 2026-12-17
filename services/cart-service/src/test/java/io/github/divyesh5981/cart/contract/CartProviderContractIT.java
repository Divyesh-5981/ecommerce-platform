package io.github.divyesh5981.cart.contract;

import static io.github.divyesh5981.cart.support.FakeCatalog.product;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import io.github.divyesh5981.cart.support.FakeCatalog;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.UUID;
import org.apache.hc.core5.http.HttpRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Cart keeps what it promised to the services that call it. */
@IntegrationTest
@Provider("cart-service")
@PactFolder("../../contracts")
class CartProviderContractIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private RestTestClient client;
  @Autowired private FakeCatalog catalog;
  @LocalServerPort private int port;

  private final String token = FakeKeycloak.tokenWithoutRoles(UUID.randomUUID().toString());

  @BeforeEach
  void callOurselves(PactVerificationContext contract) {
    contract.setTarget(new HttpTestTarget("127.0.0.1", port));
  }

  /** The token in the contract is only an example. We use one that is valid today. */
  @TestTemplate
  @ExtendWith(PactVerificationSpring7Provider.class)
  void keepsTheContract(PactVerificationContext contract, HttpRequest request) {
    request.setHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    contract.verifyInteraction();
  }

  @State("the customer has a product in the cart")
  void putALampIntoTheCart() {
    catalog.sells(product(LAMP, "Lamp", "10.00", "USD"));
    client
        .put()
        .uri("/api/v1/cart/items/" + LAMP)
        .headers(headers -> headers.setBearerAuth(token))
        .contentType(MediaType.APPLICATION_JSON)
        .body("{\"quantity\": 3}")
        .exchange()
        .expectStatus()
        .isNoContent();
  }
}
