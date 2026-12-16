package io.github.divyesh5981.notification;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class NotificationAccess {

  @Bean
  AccessRules nothingIsOpen() {
    return requests -> {};
  }
}
