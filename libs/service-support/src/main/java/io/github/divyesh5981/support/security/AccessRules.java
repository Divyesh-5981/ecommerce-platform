package io.github.divyesh5981.support.security;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

/** Opens the endpoints of one service. Whatever it does not mention stays closed. */
@FunctionalInterface
public interface AccessRules {

  void define(
      AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry
          requests);
}
