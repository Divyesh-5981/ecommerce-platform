package io.github.divyesh5981.catalog.contract;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import com.jayway.jsonpath.JsonPath;
import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Catalog keeps what it promised to the services that call it. */
@IntegrationTest
@Provider("catalog-service")
@PactFolder("../../contracts")
class CatalogProviderContractIT {

  private static final String PRODUCTS = "/api/v1/products";
  private static final AtomicInteger CREATED = new AtomicInteger();

  @Autowired private RestTestClient client;
  @LocalServerPort private int port;

  private final String admin = FakeKeycloak.tokenFor("adam", "admin");

  @BeforeEach
  void callOurselves(PactVerificationContext contract) {
    contract.setTarget(new HttpTestTarget("127.0.0.1", port));
  }

  @TestTemplate
  @ExtendWith(PactVerificationSpring7Provider.class)
  void keepsTheContract(PactVerificationContext contract) {
    contract.verifyInteraction();
  }

  @State("a product is for sale")
  Map<String, Object> productForSale() {
    return Map.of("productId", createProduct());
  }

  @State("a product is no longer sold")
  Map<String, Object> productNoLongerSold() {
    String id = createProduct();
    client
        .delete()
        .uri(PRODUCTS + "/" + id)
        .headers(headers -> headers.setBearerAuth(admin))
        .exchange()
        .expectStatus()
        .isNoContent();
    return Map.of("productId", id);
  }

  private String createProduct() {
    String answer =
        client
            .post()
            .uri(PRODUCTS)
            .headers(headers -> headers.setBearerAuth(admin))
            .contentType(MediaType.APPLICATION_JSON)
            .body(
                """
                {"sku": "%s", "name": "Desk lamp", "description": "Warm light",
                 "price": {"amount": 19.99, "currency": "USD"}, "category": "home"}
                """
                    .formatted("CONTRACT-" + CREATED.incrementAndGet()))
            .exchange()
            .expectStatus()
            .isCreated()
            .returnResult(String.class)
            .getResponseBody();
    return JsonPath.read(answer, "$.id");
  }
}
