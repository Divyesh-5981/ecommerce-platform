package io.github.divyesh5981.support.web;

import io.github.divyesh5981.support.security.CustomerId;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(OpenAPI.class)
public class ApiDocsAutoConfiguration {

  static {
    // The customer comes from the token. Without this the page asks for it as a parameter.
    SpringDocUtils.getConfig().addRequestWrapperToIgnore(CustomerId.class);
  }

  private static final String TOKEN = "token";

  /**
   * A relative address, so "Try it out" calls the gateway and our internal address stays hidden.
   */
  @Bean
  OpenAPI apiDescription() {
    var bearerToken = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer");
    return new OpenAPI()
        .servers(List.of(new Server().url("/")))
        .components(new Components().addSecuritySchemes(TOKEN, bearerToken))
        .addSecurityItem(new SecurityRequirement().addList(TOKEN));
  }

  @Bean
  CompleteRecords completeRecords() {
    return new CompleteRecords();
  }

  @Bean
  DescribedFailures describedFailures() {
    return new DescribedFailures();
  }
}
