package io.github.divyesh5981.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.ApiDescription;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ApiDocsIT {

  @Autowired private RestTestClient client;

  @Test
  void namesEveryErrorCode() {
    ApiDescription.of(client).expectEveryCodeOf(CatalogErrorCode.class);
  }

  @Test
  void describesPatternsForTheWholeText() {
    ApiDescription.of(client).expectPatternsForTheWholeText();
  }

  @Test
  void describesTheAnswersOfAnEndpoint() {
    var description = ApiDescription.of(client);

    assertThat(description.answersOf("post", "/api/v1/products"))
        .containsExactlyInAnyOrder("201", "400", "409", "default");
    assertThat(description.answersOf("get", "/api/v1/categories"))
        .containsExactlyInAnyOrder("200", "default");
  }

  @Test
  void saysThatEveryPartOfAProductIsAlwaysThere() {
    assertThat(ApiDescription.of(client).requiredPartsOf("ProductResponse"))
        .contains("id", "sku", "name", "description", "price", "category");
  }

  @Test
  void doesNotRevealWhereTheServiceRuns() {
    assertThat(ApiDescription.of(client).<String>read("$.servers[0].url")).isEqualTo("/");
  }
}
