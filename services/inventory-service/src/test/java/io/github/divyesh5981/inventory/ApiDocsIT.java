package io.github.divyesh5981.inventory;

import io.github.divyesh5981.inventory.support.IntegrationTest;
import io.github.divyesh5981.support.test.ApiDescription;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocsIT {

  @Autowired private RestTestClient client;

  @Test
  void namesEveryErrorCode() {
    ApiDescription.of(client).expectEveryCodeOf(InventoryErrorCode.class);
  }

  @Test
  void describesPatternsForTheWholeText() {
    ApiDescription.of(client).expectPatternsForTheWholeText();
  }
}
