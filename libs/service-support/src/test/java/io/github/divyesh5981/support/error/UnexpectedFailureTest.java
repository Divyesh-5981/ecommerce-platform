package io.github.divyesh5981.support.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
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
}
