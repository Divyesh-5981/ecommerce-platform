package io.github.divyesh5981.journey.support;

import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.client.RestTestClient;

final class Gateway {

  private Gateway() {}

  static RestTestClient as(String user) {
    return RestTestClient.bindToServer()
        .baseUrl(Settings.SHOP)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + new LoginPage().tokenFor(user))
        .build();
  }
}
