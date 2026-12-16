package io.github.divyesh5981.support.redis;

import io.github.divyesh5981.support.error.OutageDetector;
import io.lettuce.core.ClientOptions.DisconnectedBehavior;
import io.lettuce.core.RedisCommandExecutionException;
import io.lettuce.core.RedisException;
import java.util.Objects;
import java.util.stream.Stream;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientOptionsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.RedisSystemException;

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

  /** Redis answering with an error is our bug. Redis not answering at all is an outage. */
  @Bean
  OutageDetector redisOutageDetector() {
    return exception ->
        Stream.iterate((Throwable) exception, Objects::nonNull, Throwable::getCause)
            .anyMatch(RedisFailFastAutoConfiguration::isUnreachable);
  }

  private static boolean isUnreachable(Throwable exception) {
    return exception instanceof RedisSystemException
        && exception.getCause() instanceof RedisException cause
        && !(cause instanceof RedisCommandExecutionException);
  }
}
