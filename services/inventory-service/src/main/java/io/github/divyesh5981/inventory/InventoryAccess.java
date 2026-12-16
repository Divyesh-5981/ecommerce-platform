package io.github.divyesh5981.inventory;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class InventoryAccess {

  @Bean
  AccessRules onlyAdminsSeeAndChangeStock() {
    return requests -> requests.requestMatchers("/api/*/stock/**").hasRole("admin");
  }
}
