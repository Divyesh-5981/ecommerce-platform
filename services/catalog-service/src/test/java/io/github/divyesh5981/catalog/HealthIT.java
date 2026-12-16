package io.github.divyesh5981.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
@TestPropertySource(properties = "management.prometheus.metrics.export.enabled=true")
class HealthIT {

  @Autowired private RestTestClient client;
  @LocalManagementPort private int managementPort;

  @ParameterizedTest
  @ValueSource(strings = {"/livez", "/readyz"})
  void reportsUpOnTheMainPort(String path) {
    client
        .get()
        .uri(path)
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo("UP");
  }

  @ParameterizedTest
  @CsvSource({"/actuator/prometheus, 404", "/actuator/health, 404", "/actuator/env, 401"})
  void keepsEverythingElseOffTheMainPort(String path, int status) {
    client.get().uri(path).exchange().expectStatus().isEqualTo(status);
  }

  @Test
  void countsRequestsByTheirPatternAndSpeed() {
    client.get().uri("/readyz").exchange();
    client.get().uri("/api/v1/products/{id}", "00000000-0000-0000-0000-000000000000").exchange();

    String metrics =
        management()
            .get()
            .uri("/actuator/prometheus")
            .exchange()
            .expectStatus()
            .isOk()
            .returnResult(String.class)
            .getResponseBody();

    assertThat(metrics)
        .containsPattern(
            "http_server_requests_seconds_bucket\\{.*status=\"404\",uri=\"/api/\\{version}/products/\\{id}\".*le=\"0.25\"}")
        .contains("hikaricp_connections_active")
        .doesNotContain("readyz");
  }

  @Test
  void doesNotExposeOtherManagementEndpoints() {
    management().get().uri("/actuator/env").exchange().expectStatus().isUnauthorized();
  }

  private RestTestClient management() {
    return RestTestClient.bindToServer().baseUrl("http://localhost:" + managementPort).build();
  }
}
