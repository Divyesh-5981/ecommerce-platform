package io.github.divyesh5981.order.cart;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration(proxyBeanMethods = false)
@ImportHttpServices(group = CartClientConfiguration.CART, types = CartClient.class)
class CartClientConfiguration {

  static final String CART = "cart";

  /** Cart shows a cart only to its owner, so we ask in the name of the customer. */
  @Bean
  RestClientHttpServiceGroupConfigurer passTheCustomersTokenToCart() {
    return groups ->
        groups
            .filterByName(CART)
            .forEachClient((group, client) -> client.requestInterceptor(withCustomersToken()));
  }

  private static ClientHttpRequestInterceptor withCustomersToken() {
    return (request, body, execution) -> {
      if (SecurityContextHolder.getContext().getAuthentication()
          instanceof JwtAuthenticationToken customer) {
        request.getHeaders().setBearerAuth(customer.getToken().getTokenValue());
      }
      return execution.execute(request, body);
    };
  }
}
