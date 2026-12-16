package io.github.divyesh5981.support.redis;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.support.error.OutageDetector;
import io.lettuce.core.RedisCommandExecutionException;
import io.lettuce.core.RedisException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisSystemException;

class RedisOutageDetectorTest {

  private final OutageDetector detector =
      new RedisFailFastAutoConfiguration().redisOutageDetector();

  @Test
  void seesALostConnectionAsAnOutage() {
    assertThat(detector.isOutage(wrap(new RedisException("Currently not connected")))).isTrue();
  }

  @Test
  void seesItAlsoInsideAnotherFailureAsKafkaReportsIt() {
    var lost = wrap(new RedisException("Currently not connected"));

    assertThat(detector.isOutage(new IllegalStateException("Listener failed", lost))).isTrue();
  }

  @Test
  void seesAnErrorAnswerAsABug() {
    assertThat(detector.isOutage(wrap(new RedisCommandExecutionException("WRONGTYPE")))).isFalse();
  }

  @Test
  void ignoresFailuresThatHaveNothingToDoWithRedis() {
    assertThat(detector.isOutage(new IllegalStateException())).isFalse();
  }

  private static RedisSystemException wrap(RedisException cause) {
    return new RedisSystemException("Redis exception", cause);
  }
}
