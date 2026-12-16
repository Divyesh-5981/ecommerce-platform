package io.github.divyesh5981.catalog;

import io.github.divyesh5981.support.security.AccessRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

@Configuration(proxyBeanMethods = false)
class CatalogAccess {

  // The version is a wildcard, because Spring serves /api/1/products as well as /api/v1/products.
  @Bean
  AccessRules anyoneReadsAndAdminsWrite() {
    return requests ->
        requests
            .requestMatchers(HttpMethod.GET, "/api/*/products/**", "/api/*/categories")
            .permitAll()
            .requestMatchers("/api/*/products/**")
            .hasRole("admin");
  }
}
