package io.github.divyesh5981.catalog.error;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class ErrorFormatIT {

  @Autowired private RestTestClient client;

  @ParameterizedTest
  @CsvSource({
    "/api/v1/products/a/b/c, 404, NOT_FOUND",
    "/api/v9/categories, 400, BAD_REQUEST",
    "/api/latest/categories, 400, BAD_REQUEST",
    "/api/v1/nothing-here, 401, NOT_LOGGED_IN",
    "/nothing-here, 401, NOT_LOGGED_IN"
  })
  void usesTheSameFormatForErrorsRaisedBySpring(String path, int status, String code) {
    client
        .get()
        .uri(path)
        .exchange()
        .expectStatus()
        .isEqualTo(status)
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.status")
        .isEqualTo(status)
        .jsonPath("$.code")
        .isEqualTo(code);
  }

  @Test
  void usesTheSameFormatForAWrongMethod() {
    client
        .delete()
        .uri("/api/v1/products")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenFor("adam", "admin")))
        .exchange()
        .expectStatus()
        .isEqualTo(405)
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("METHOD_NOT_ALLOWED");
  }
}
