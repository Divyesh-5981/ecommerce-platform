package io.github.divyesh5981.support.web;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@AutoConfiguration
public class ApiVersioningAutoConfiguration implements WebMvcConfigurer {

  private static final String API_PREFIX = "/api/";
  private static final int VERSION_SEGMENT = 1;

  @Override
  public void configureApiVersioning(ApiVersionConfigurer configurer) {
    // Health checks and API docs have no version in their path, so only /api paths are versioned.
    configurer.usePathSegment(VERSION_SEGMENT, path -> path.value().startsWith(API_PREFIX));
  }
}
