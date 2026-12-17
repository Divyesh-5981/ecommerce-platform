package io.github.divyesh5981.journey.support;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Opens customer accounts in Keycloak. They vanish with its next new container. */
final class Accounts {

  private final RestClient keycloak = RestClient.create(Settings.LOGIN.replace("/realms/shop", ""));
  private final String token = logInAsAdmin();

  void open(String name) {
    try {
      keycloak
          .post()
          .uri("/admin/realms/shop/users")
          .headers(headers -> headers.setBearerAuth(token))
          .contentType(MediaType.APPLICATION_JSON)
          .body(
              Map.of(
                  "username",
                  name,
                  "email",
                  name + "@example.com",
                  "emailVerified",
                  true,
                  "firstName",
                  name,
                  "lastName",
                  "Storm",
                  "enabled",
                  true,
                  "credentials",
                  List.of(Map.of("type", "password", "value", Settings.password()))))
          .retrieve()
          .toBodilessEntity();
    } catch (HttpClientErrorException exception) {
      boolean fromAnEarlierStorm = exception.getStatusCode() == HttpStatus.CONFLICT;
      if (!fromAnEarlierStorm) {
        throw exception;
      }
    }
  }

  private String logInAsAdmin() {
    var form = new LinkedMultiValueMap<String, String>();
    form.add("grant_type", "password");
    form.add("client_id", "admin-cli");
    form.add("username", "admin");
    form.add("password", Settings.secret("KEYCLOAK_ADMIN_PASSWORD"));
    return keycloak
        .post()
        .uri("/realms/master/protocol/openid-connect/token")
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .body(form)
        .retrieve()
        .body(Token.class)
        .value();
  }

  private record Token(@JsonProperty("access_token") String value) {}
}
