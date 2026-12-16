package io.github.divyesh5981.support.error;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class DatabaseTroubleTest {

  private final RestTestClient client =
      RestTestClient.bindToController(new BrokenController())
          .configureServer(server -> server.setControllerAdvice(new ApiExceptionHandler(List.of())))
          .build();

  @Test
  void asksTheClientToRetryWhenTheDatabaseIsDown() {
    expectUnavailable("/down");
  }

  @Test
  void asksTheClientToRetryWhenAQueryTakesTooLong() {
    expectUnavailable("/slow");
  }

  private void expectUnavailable(String path) {
    client
        .get()
        .uri(path)
        .exchange()
        .expectStatus()
        .isEqualTo(503)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TEMPORARILY_UNAVAILABLE");
  }

  @RestController
  static class BrokenController {

    @GetMapping("/down")
    void down() {
      throw new CannotCreateTransactionException("no connection");
    }

    @GetMapping("/slow")
    void slow() {
      throw new QueryTimeoutException("statement cancelled");
    }
  }
}
