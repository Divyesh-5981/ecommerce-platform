package io.github.divyesh5981.journey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.journey.support.Customer;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.ExchangeResult;

/** One customer must not be able to spoil the shop for the others. */
class GreedyCustomerJourney {

  private static final int MORE_THAN_A_FULL_BUCKET = 300;

  private final Customer alice = Customer.logIn("alice");
  private final Customer bob = Customer.logIn("bob");

  @Test
  void onlyTheGreedyCustomerIsRefused() throws Exception {
    List<ExchangeResult> answers;
    try (var threads = Executors.newFixedThreadPool(20)) {
      var requests =
          Stream.generate(() -> threads.submit(() -> look(bob)))
              .limit(MORE_THAN_A_FULL_BUCKET)
              .toList();

      await()
          .pollInterval(Duration.ofMillis(50))
          .until(() -> {
            assertThat(look(alice).getStatus()).isEqualTo(HttpStatus.OK);
            return requests.getLast().isDone();
          });
      answers = requests.stream().map(GreedyCustomerJourney::resultOf).toList();
    }

    assertThat(answers)
        .extracting(ExchangeResult::getStatus)
        .containsOnly(HttpStatus.OK, HttpStatus.TOO_MANY_REQUESTS);
    assertThat(answers)
        .filteredOn(answer -> answer.getStatus() != HttpStatus.OK)
        .allSatisfy(refused ->
            assertThat(refused.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER))
                .isNotBlank());
    await()
        .pollDelay(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(look(bob).getStatus()).isEqualTo(HttpStatus.OK));
  }

  private static ExchangeResult look(Customer customer) {
    return customer.looksAtCart().returnResult(Void.class);
  }

  private static ExchangeResult resultOf(Future<ExchangeResult> request) {
    try {
      return request.get();
    } catch (InterruptedException | ExecutionException exception) {
      throw new IllegalStateException(exception);
    }
  }
}
