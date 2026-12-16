package io.github.divyesh5981.gateway;

import io.github.divyesh5981.support.web.ApiVersioningAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Passes the API version on without reading it. The services know which versions they have. */
@SpringBootApplication(exclude = ApiVersioningAutoConfiguration.class)
public class GatewayApplication {

  public static void main(String[] args) {
    SpringApplication.run(GatewayApplication.class, args);
  }
}
