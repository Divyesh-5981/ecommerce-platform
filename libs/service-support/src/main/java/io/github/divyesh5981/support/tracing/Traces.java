package io.github.divyesh5981.support.tracing;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Carries a trace over a gap that Spring cannot see, such as a table that a job reads later. Save
 * {@link #current()} with the data, and {@link #continueFrom} it when the work goes on.
 */
public final class Traces {

  /** The name that HTTP and Kafka use for it too. */
  public static final String HEADER = "traceparent";

  private final Tracer tracer;
  private final Propagator propagator;

  public Traces(Tracer tracer, Propagator propagator) {
    this.tracer = tracer;
    this.propagator = propagator;
  }

  public @Nullable String current() {
    Span span = tracer.currentSpan();
    if (span == null) {
      return null;
    }
    Map<String, String> headers = new HashMap<>();
    propagator.inject(span.context(), headers, Map::put);
    return headers.get(HEADER);
  }

  /** Starts a new trace if there is none to continue. */
  public void continueFrom(@Nullable String traceparent, String step, Runnable work) {
    Map<String, String> headers = traceparent == null ? Map.of() : Map.of(HEADER, traceparent);
    Span span = propagator.extract(headers, Map::get).name(step).start();
    try (var scope = tracer.withSpan(span)) {
      work.run();
    } catch (RuntimeException exception) {
      span.error(exception);
      throw exception;
    } finally {
      span.end();
    }
  }
}
