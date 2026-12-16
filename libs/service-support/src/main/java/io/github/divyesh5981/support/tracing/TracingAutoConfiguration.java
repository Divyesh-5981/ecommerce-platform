package io.github.divyesh5981.support.tracing;

import io.micrometer.observation.ObservationPredicate;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.micrometer.tracing.opentelemetry.autoconfigure.OpenTelemetryTracingAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.server.observation.ServerRequestObservationContext;

@AutoConfiguration(after = OpenTelemetryTracingAutoConfiguration.class)
public class TracingAutoConfiguration {

  @Bean
  @ConditionalOnBean(Tracer.class)
  Traces traces(Tracer tracer, Propagator propagator) {
    return new Traces(tracer, propagator);
  }

  /** Health checks would fill the traces, and make our answers look faster than they are. */
  @Bean
  ObservationPredicate ignoreHealthChecks() {
    return (name, context) ->
        !(context instanceof ServerRequestObservationContext request && isCheck(request));
  }

  private static boolean isCheck(ServerRequestObservationContext request) {
    String path = request.getCarrier().getRequestURI();
    return path.equals("/livez") || path.equals("/readyz") || path.startsWith("/actuator/");
  }
}
