package io.github.divyesh5981.cart.contract;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.LambdaDsl;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.cart.catalog.CatalogProduct;
import io.github.divyesh5981.cart.catalog.CatalogProducts;
import io.github.divyesh5981.cart.support.FakeCatalog;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What Cart needs from Catalog. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "catalog-service")
class CatalogConsumerContractIT {

  private static final String LOOKUP = "/api/v1/products/lookup";
  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private FakeCatalog fakeCatalog;
  @Autowired private CatalogProducts products;

  @Pact(consumer = "cart-service", provider = "catalog-service")
  V4Pact productForSale(PactDslWithProvider catalog) {
    return catalog
        .given("a product is for sale")
        .uponReceiving("a lookup of a product that is for sale")
        .method("GET")
        .path(LOOKUP)
        .queryParameterFromProviderState("ids", "${productId}", LAMP.toString())
        .willRespondWith()
        .status(200)
        .body(
            LambdaDsl.newJsonArrayMinLike(
                    1,
                    found ->
                        found.object(product ->
                            product
                                .uuid("id", LAMP)
                                .stringType("name", "Lamp")
                                .object("price", MessageContract::money)))
                .build())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "cart-service", provider = "catalog-service")
  V4Pact productNoLongerSold(PactDslWithProvider catalog) {
    return catalog
        .given("a product is no longer sold")
        .uponReceiving("a lookup of a product that is no longer sold")
        .method("GET")
        .path(LOOKUP)
        .queryParameterFromProviderState("ids", "${productId}", LAMP.toString())
        .willRespondWith()
        .status(200)
        .body("[]", "application/json")
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "productForSale")
  void readsNameAndPrice(MockServer catalog) {
    fakeCatalog.forwardTo(catalog.getUrl());

    CatalogProduct lamp = products.find(Set.of(LAMP)).get(LAMP);

    assertThat(lamp.name()).isEqualTo("Lamp");
    assertThat(lamp.price().amount()).isEqualByComparingTo("49.5");
    assertThat(lamp.price().currency()).isEqualTo("USD");
  }

  @Test
  @PactTestFor(pactMethod = "productNoLongerSold")
  void seesThatAProductIsNoLongerSold(MockServer catalog) {
    fakeCatalog.forwardTo(catalog.getUrl());

    assertThat(products.find(Set.of(LAMP))).isEmpty();
  }
}
