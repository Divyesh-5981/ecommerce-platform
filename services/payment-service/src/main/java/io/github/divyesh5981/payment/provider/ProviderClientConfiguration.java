package io.github.divyesh5981.payment.provider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = ProviderClientConfiguration.PROVIDER, types = ProviderClient.class)
class ProviderClientConfiguration {

  static final String PROVIDER = "payment-provider";

  @Bean
  RestClientHttpServiceGroupConfigurer proveWhoWeAreToTheProvider(
      @Value("${payments.provider-key}") String key) {
    return groups ->
        groups
            .filterByName(PROVIDER)
            .forEachClient(
                (group, client) -> client.defaultHeaders(headers -> headers.setBearerAuth(key)));
  }
}
