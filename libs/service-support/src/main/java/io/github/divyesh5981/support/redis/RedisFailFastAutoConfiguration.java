package io.github.divyesh5981.support.redis;

import io.lettuce.core.ClientOptions.DisconnectedBehavior;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * While Redis is unreachable, Lettuce normally queues commands until they time out. Every request
 * would then wait for nothing, so commands fail at once instead.
 */
@AutoConfiguration(before = DataRedisAutoConfiguration.class)
@ConditionalOnClass(LettuceClientOptionsBuilderCustomizer.class)
public class RedisFailFastAutoConfiguration {

  @Bean
  LettuceClientOptionsBuilderCustomizer failFastWhenRedisIsUnreachable() {
    return options -> options.disconnectedBehavior(DisconnectedBehavior.REJECT_COMMANDS);
  }
}
