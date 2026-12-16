package io.github.divyesh5981.catalog;

import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class AccessIT {

  @Autowired private RestTestClient client;

  @ParameterizedTest
  @ValueSource(strings = {"/api/v1/products", "/api/v1/categories", "/v3/api-docs"})
  void letsAnyoneRead(String path) {
    client.get().uri(path).exchange().expectStatus().isOk();
  }

  @Test
  void refusesAWriteWithoutAToken() {
    client
        .post()
        .uri("/api/v1/products")
        .exchange()
        .expectStatus()
        .isUnauthorized()
        .expectHeader()
        .valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("NOT_LOGGED_IN");
  }

  @ParameterizedTest
  @MethodSource
  void refusesATokenThatIsNotForUs(String token) {
    write("/api/v1/products", token)
        .expectStatus()
        .isUnauthorized()
        .expectHeader()
        .valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"")
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("NOT_LOGGED_IN");
  }

  static Stream<Arguments> refusesATokenThatIsNotForUs() {
    return Stream.of(
        argumentSet("forged", FakeKeycloak.forgedToken("adam", "admin")),
        argumentSet("expired", FakeKeycloak.expiredToken("adam")),
        argumentSet("for another API", FakeKeycloak.tokenForAnotherApi("adam")),
        argumentSet("from another issuer", FakeKeycloak.tokenFromAnotherIssuer("adam")),
        argumentSet("not a token", "nonsense"));
  }

  /** Spring serves version 1 under both paths, so a rule for only one of them is an open door. */
  @ParameterizedTest
  @ValueSource(strings = {"/api/v1/products", "/api/1/products"})
  void refusesACustomerWhoTriesToChangeProducts(String path) {
    write(path, FakeKeycloak.tokenWithoutRoles("alice"))
        .expectStatus()
        .isForbidden()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("NOT_ALLOWED");
    write(path, FakeKeycloak.tokenFor("alice", "customer")).expectStatus().isForbidden();
  }

  @Test
  void keepsAnythingThatIsNotListedClosedEvenForAnAdmin() {
    client
        .get()
        .uri("/actuator/env")
        .headers(headers -> headers.setBearerAuth(FakeKeycloak.tokenFor("adam", "admin")))
        .exchange()
        .expectStatus()
        .isForbidden();
  }

  private ResponseSpec write(String path, String token) {
    return client
        .post()
        .uri(path)
        .headers(headers -> headers.setBearerAuth(token))
        .contentType(MediaType.APPLICATION_JSON)
        .body("{}")
        .exchange();
  }
}
