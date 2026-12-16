package io.github.divyesh5981.catalog.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
class RedisContainer {

  @Bean
  @ServiceConnection
  com.redis.testcontainers.RedisContainer redis() {
    return new com.redis.testcontainers.RedisContainer("redis:8.12.2-alpine");
  }
}
