package io.github.divyesh5981.cart;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class CartAccess {

  @Bean
  AccessRules everyCustomerHasACart() {
    return requests -> requests.requestMatchers("/api/*/cart/**").authenticated();
  }
}
