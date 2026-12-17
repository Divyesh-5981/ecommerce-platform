package io.github.divyesh5981.inventory;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

@Configuration(proxyBeanMethods = false)
class InventoryAccess {

  @Bean
  AccessRules onlyAdminsSeeExactNumbers() {
    return requests ->
        requests
            .requestMatchers(HttpMethod.GET, "/api/*/availability")
            .permitAll()
            .requestMatchers("/api/*/stock/**")
            .hasRole("admin");
  }
}
