package io.github.divyesh5981.order;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.support.test.ApiDescription;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocsIT {

  @Autowired private RestTestClient client;

  @Test
  void namesEveryErrorCode() {
    ApiDescription.of(client).expectEveryCodeOf(OrderErrorCode.class);
  }

  @Test
  void saysThatANewOrderIsOnlyAccepted() {
    assertThat(ApiDescription.of(client).answersOf("post", "/api/v1/orders"))
        .containsExactlyInAnyOrder("202", "400", "409", "503", "default");
  }

  @Test
  void saysThatMostOrdersHaveNoCancelReason() {
    assertThat(ApiDescription.of(client).requiredPartsOf("OrderResponse"))
        .contains("id", "status", "items", "total", "createdAt")
        .doesNotContain("cancelReason");
  }

  @Test
  void describesPatternsForTheWholeText() {
    ApiDescription.of(client).expectPatternsForTheWholeText();
  }
}
