package io.github.divyesh5981.journey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.journey.support.Customer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

/** One customer must not be able to spoil the shop for the others. */
class GreedyCustomerJourney {

  private static final int MORE_THAN_A_FULL_BUCKET = 300;

  private final Customer alice = Customer.logIn("alice");
  private final Customer bob = Customer.logIn("bob");

  @Test
  void onlyTheGreedyCustomerIsRefused() throws Exception {
    List<Callable<HttpStatusCode>> greedy =
        Stream.<Callable<HttpStatusCode>>generate(() -> () -> look(bob))
            .limit(MORE_THAN_A_FULL_BUCKET)
            .toList();
    try (var threads = Executors.newFixedThreadPool(20)) {
      List<Future<HttpStatusCode>> answers = greedy.stream().map(threads::submit).toList();

      while (!answers.getLast().isDone()) {
        assertThat(look(alice)).isEqualTo(HttpStatus.OK);
        Thread.sleep(50);
      }

      assertThat(answers)
          .extracting(Future::get)
          .contains(HttpStatus.OK, HttpStatus.TOO_MANY_REQUESTS);
    }
    assertThat(waitingTimeOf(bob)).isNotBlank();

    await()
        .pollDelay(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(look(bob)).isEqualTo(HttpStatus.OK));
  }

  private static HttpStatusCode look(Customer customer) {
    return customer.looksAtCart().returnResult(Void.class).getStatus();
  }

  private static String waitingTimeOf(Customer customer) {
    while (true) {
      var answer = customer.looksAtCart().returnResult(Void.class);
      if (answer.getStatus().equals(HttpStatus.TOO_MANY_REQUESTS)) {
        return answer.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER);
      }
    }
  }
}
