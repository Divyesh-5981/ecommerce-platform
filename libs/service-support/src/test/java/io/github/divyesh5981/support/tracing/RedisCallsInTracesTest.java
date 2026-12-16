package io.github.divyesh5981.support.tracing;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.tracing.exporter.SpanExportingPredicate;
import io.micrometer.tracing.otel.bridge.OtelFinishedSpan;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import org.junit.jupiter.api.Test;

class RedisCallsInTracesTest {

  // Without a receiver, OpenTelemetry records nothing at all.
  private final SpanProcessor receiver = SimpleSpanProcessor.create(SpanExporter.composite());
  private final Tracer tracer =
      SdkTracerProvider.builder().addSpanProcessor(receiver).build().get("test");
  private final SpanExportingPredicate rule =
      new TracingAutoConfiguration().ignoreRedisCallsOnTheirOwn();

  @Test
  void leavesOutARedisCallThatBelongsToNothing() {
    assertThat(isSent(redisCall(Context.root()))).isFalse();
  }

  @Test
  void keepsARedisCallThatIsPartOfARequest() {
    Span request = tracer.spanBuilder("request").startSpan();

    assertThat(isSent(redisCall(Context.root().with(request)))).isTrue();
    assertThat(isSent(request)).isTrue();
  }

  private Span redisCall(Context parent) {
    return tracer
        .spanBuilder("info")
        .setParent(parent)
        .setAttribute("db.system", "redis")
        .startSpan();
  }

  private boolean isSent(Span span) {
    span.end();
    return rule.isExportable(OtelFinishedSpan.fromOtel(((ReadableSpan) span).toSpanData()));
  }
}
