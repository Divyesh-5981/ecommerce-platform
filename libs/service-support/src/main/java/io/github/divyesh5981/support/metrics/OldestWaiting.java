package io.github.divyesh5981.support.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Measures how long the oldest of some things has been waiting, and zero if nothing waits. A count
 * cannot tell many that wait for a second from one that waits for an hour.
 */
public final class OldestWaiting {

  private OldestWaiting() {}

  public static MeterBinder gauge(
      String name, String description, Supplier<Optional<Instant>> oldest) {
    return registry ->
        Gauge.builder(name, () -> secondsSince(oldest.get()))
            .description(description)
            .baseUnit("seconds")
            .register(registry);
  }

  /** The database wrote the start with its own clock, which can be slightly ahead of ours. */
  private static double secondsSince(Optional<Instant> start) {
    return start
        .map(time -> Math.max(0, Duration.between(time, Instant.now()).toMillis()) / 1000.0)
        .orElse(0.0);
  }
}
