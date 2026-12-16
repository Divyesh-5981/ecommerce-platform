package io.github.divyesh5981.catalog.product;

import java.time.Duration;
import org.springframework.boot.cache.autoconfigure.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;
import tools.jackson.databind.json.JsonMapper;

/**
 * Caching wraps around the transaction. An entry is removed only after the change is committed, and
 * a cached answer needs no database connection at all.
 */
@Configuration(proxyBeanMethods = false)
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
class ProductCacheConfiguration implements CachingConfigurer {

  // Raise the number when ProductResponse changes shape, so a new release never reads old entries.
  static final String PRODUCTS = "products-v1";

  // A read that overlaps an update can store the old product again. This limits how long it stays.
  private static final Duration LONGEST_STALE_TIME = Duration.ofSeconds(60);

  @Bean
  RedisCacheManagerBuilderCustomizer productCache(JsonMapper json) {
    var serializer = new JacksonJsonRedisSerializer<>(json, ProductResponse.class);
    return caches ->
        caches
            .disableCreateOnMissingCache()
            .withCacheConfiguration(
                PRODUCTS,
                RedisCacheConfiguration.defaultCacheConfig()
                    .entryTtl(LONGEST_STALE_TIME)
                    .disableCachingNullValues()
                    .serializeValuesWith(SerializationPair.fromSerializer(serializer)));
  }

  /** The cache makes us faster. It must never make us fail. */
  @Override
  public CacheErrorHandler errorHandler() {
    return new LoggingCacheErrorHandler();
  }
}
