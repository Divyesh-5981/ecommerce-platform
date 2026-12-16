package io.github.divyesh5981.catalog.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
class ApiVersioningConfiguration implements WebMvcConfigurer {

  private static final String API_PREFIX = "/api/";
  private static final int VERSION_SEGMENT = 1;

  @Override
  public void configureApiVersioning(ApiVersionConfigurer configurer) {
    // Health checks and API docs have no version in their path, so only /api paths are versioned.
    configurer.usePathSegment(VERSION_SEGMENT, path -> path.value().startsWith(API_PREFIX));
  }
}
