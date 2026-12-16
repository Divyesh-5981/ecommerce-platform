package io.github.divyesh5981.support.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

class UnexpectedFailureTest {

  @Test
  void hidesInternalDetailsFromTheClient() {
    ProblemDetail problem =
        new ApiExceptionHandler(List.of())
            .handleUnexpected(new IllegalStateException("password=secret at db-host-1"));

    assertThat(problem.getStatus()).isEqualTo(500);
    assertThat(problem.getProperties()).containsEntry("code", "INTERNAL_ERROR");
    assertThat(problem.toString()).doesNotContain("secret", "db-host-1", "IllegalState");
  }

  @Test
  void givesTheClientTheTraceIdToReport() {
    try (var trace = MDC.putCloseable("traceId", "4bf92f3577b34da6a3ce929d0e0e4736")) {
      ProblemDetail problem =
          new ApiExceptionHandler(List.of()).handleUnexpected(new IllegalStateException());

      assertThat(problem.getProperties())
          .containsEntry("traceId", "4bf92f3577b34da6a3ce929d0e0e4736");
    }
  }
}
