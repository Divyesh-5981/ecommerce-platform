package io.github.divyesh5981.support.test;

import com.redis.testcontainers.RedisContainer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
public class RedisServer {

  @Bean
  @ServiceConnection
  RedisContainer redis() {
    return new RedisContainer("redis:8.12.2-alpine");
  }
}
