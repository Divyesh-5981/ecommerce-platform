package io.github.divyesh5981.cart;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.test.ApiDescription;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocsIT {

  @Autowired private RestTestClient client;

  @Test
  void namesEveryErrorCode() {
    ApiDescription.of(client).expectEveryCodeOf(CartErrorCode.class);
  }

  @Test
  void describesPatternsForTheWholeText() {
    ApiDescription.of(client).expectPatternsForTheWholeText();
  }

  @Test
  void saysThatAPriceCanBeMissing() {
    var description = ApiDescription.of(client);

    assertThat(description.requiredPartsOf("Item"))
        .containsExactlyInAnyOrder("productId", "quantity", "availability");
    assertThat(description.<Object>read("$.components.schemas.Item.properties.name.type"))
        .asString()
        .contains("null");
  }
}
