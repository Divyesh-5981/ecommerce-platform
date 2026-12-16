package io.github.divyesh5981.gateway;

import io.github.divyesh5981.support.error.OutageDetector;
import io.github.divyesh5981.support.security.AccessRules;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.ResourceAccessException;

@Configuration(proxyBeanMethods = false)
class GatewayConfiguration {

  /**
   * A bad token is refused here. A missing one is not, because reading products needs none. Who may
   * do what is decided by the service that owns the data.
   */
  @Bean
  AccessRules servicesDecideWhoMayDoWhat() {
    return requests -> requests.requestMatchers("/api/**", "/docs/*").permitAll();
  }

  @Bean
  OutageDetector serviceOutageDetector() {
    return exception ->
        exception instanceof ResourceAccessException || exception instanceof IOException;
  }
}
