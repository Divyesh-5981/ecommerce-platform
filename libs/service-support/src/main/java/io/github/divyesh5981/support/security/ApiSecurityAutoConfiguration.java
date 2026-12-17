package io.github.divyesh5981.support.security;

import jakarta.servlet.DispatcherType;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.JwkSetUriJwtDecoderBuilderCustomizer;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.ObjectPostProcessor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationEntryPointFailureHandler;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Checks the token on every request and keeps everything closed that a service does not open. */
@AutoConfiguration(before = OAuth2ResourceServerWebSecurityAutoConfiguration.class)
@ConditionalOnWebApplication
public class ApiSecurityAutoConfiguration {

  // The metrics exist only on the management port, which nobody outside can reach.
  private static final String[] HEALTH_AND_METRICS = {
    "/livez", "/readyz", "/actuator/health/**", "/actuator/prometheus"
  };
  private static final String[] API_DOCS = {
    "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"
  };

  @Bean
  SecurityFilterChain apiSecurity(
      HttpSecurity http,
      AccessRules service,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
    AuthenticationEntryPoint notLoggedIn = notLoggedIn(errors);
    return http
        // A browser never sends our token by itself, as it does with cookies, so CSRF cannot
        // happen.
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(requests -> {
          requests.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
          requests.requestMatchers(HEALTH_AND_METRICS).permitAll();
          requests.requestMatchers(API_DOCS).permitAll();
          service.define(requests);
          requests.anyRequest().denyAll();
        })
        .oauth2ResourceServer(tokens ->
            tokens
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint(notLoggedIn)
                .withObjectPostProcessor(answerWhenKeysAreUnreachable(notLoggedIn)))
        .exceptionHandling(failures ->
            failures.accessDeniedHandler((request, response, denied) ->
                errors.resolveException(request, response, null, denied)))
        .build();
  }

  /** The default waits up to 30 seconds for Keycloak, and every request would wait with it. */
  @Bean
  JwkSetUriJwtDecoderBuilderCustomizer doNotWaitLongForKeys() {
    var requests = new SimpleClientHttpRequestFactory();
    // A lost first packet is sent again after one second. With less time, it becomes an error.
    requests.setConnectTimeout(Duration.ofMillis(1500));
    requests.setReadTimeout(Duration.ofSeconds(1));
    return decoder -> decoder.restOperations(new RestTemplate(requests));
  }

  /** Spring's own version adds a link with our internal address, which clients cannot reach. */
  private static AuthenticationEntryPoint notLoggedIn(HandlerExceptionResolver errors) {
    return (request, response, failure) -> {
      if (failure instanceof OAuth2AuthenticationException badToken) {
        String reason = badToken.getError().getErrorCode();
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"" + reason + "\"");
      } else if (!(failure instanceof AuthenticationServiceException)) {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
      }
      errors.resolveException(request, response, null, failure);
    };
  }

  /** Spring throws this failure on by default, which ends as a 500 without our error format. */
  private static ObjectPostProcessor<BearerTokenAuthenticationFilter> answerWhenKeysAreUnreachable(
      AuthenticationEntryPoint entryPoint) {
    var handler = new AuthenticationEntryPointFailureHandler(entryPoint);
    handler.setRethrowAuthenticationServiceException(false);
    return new ObjectPostProcessor<>() {
      @Override
      public <O extends BearerTokenAuthenticationFilter> O postProcess(O filter) {
        filter.setAuthenticationFailureHandler(handler);
        return filter;
      }
    };
  }
}
