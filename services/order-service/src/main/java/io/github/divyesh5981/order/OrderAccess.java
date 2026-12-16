package io.github.divyesh5981.order;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OrderAccess {

  @Bean
  AccessRules everyCustomerHasOrders() {
    return requests -> requests.requestMatchers("/api/*/orders/**").authenticated();
  }
}
