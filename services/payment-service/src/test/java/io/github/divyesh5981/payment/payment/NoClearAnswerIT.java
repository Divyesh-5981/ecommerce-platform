package io.github.divyesh5981.payment.payment;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import io.github.divyesh5981.payment.support.FakeProvider;
import io.github.divyesh5981.payment.support.IntegrationTest;
import io.github.divyesh5981.payment.support.PaymentRequests;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** The money may be taken or not. Guessing either way costs somebody money. */
@IntegrationTest
class NoClearAnswerIT {

  @Autowired private KafkaProbe kafka;
  @Autowired private FakeProvider provider;
  @Autowired private JdbcClient jdbc;
  @Autowired private CircuitBreakerRegistry circuitBreakers;

  private PaymentRequests payments;

  @BeforeEach
  void connectToPayment() {
    circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    payments = new PaymentRequests(kafka);
  }

  static Stream<Named<ResponseDefinitionBuilder>> troubles() {
    return Stream.of(
        Named.of("crashed", aResponse().withStatus(500)),
        Named.of("overloaded", aResponse().withStatus(503)),
        Named.of("too many requests", aResponse().withStatus(429)),
        Named.of("our key is wrong", aResponse().withStatus(401)),
        Named.of("the first try is still running", aResponse().withStatus(409)),
        Named.of("took too long", FakeProvider.works().withFixedDelay(600)),
        Named.of("connection broke", aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),
        Named.of("half an answer", aResponse().withFault(Fault.MALFORMED_RESPONSE_CHUNK)),
        Named.of("empty answer", aResponse().withStatus(201)),
        Named.of("redirect", aResponse().withStatus(302)));
  }

  @ParameterizedTest
  @MethodSource("troubles")
  void asksAgainWithTheSameKeyUntilTheAnswerIsClear(ResponseDefinitionBuilder trouble) {
    String card = provider.cardWithTrouble(trouble, trouble, trouble);

    UUID order = payments.take(card);

    assertThat(payments.answersFor(order)).containsExactly("PaymentSucceeded");
    assertThat(provider.chargesWith(card))
        .hasSize(4)
        .extracting(request -> request.getHeader("Idempotency-Key"))
        .containsOnly(idOf(order).toString());
  }

  @Test
  void stillAcceptsANoAfterSomeTrouble() {
    String card =
        provider.cardWithTrouble(aResponse().withStatus(500), aResponse().withStatus(402));

    UUID order = payments.take(card);

    assertThat(payments.answersFor(order)).containsExactly("PaymentRefused");
  }

  @Test
  void doesNotLetOneStrangePaymentHoldUpTheOthers() {
    String broken = provider.cardThatAlwaysGets(aResponse().withStatus(429));
    UUID stuck = payments.take(broken);

    UUID next = payments.take("pm_card_visa");

    assertThat(payments.answersFor(next)).containsExactly("PaymentSucceeded");
    assertThat(statusOf(stuck)).isEqualTo("PENDING");
  }

  @Test
  void asksAPersonBeforeTheProviderForgetsTheKey() {
    String broken = provider.cardThatAlwaysGets(aResponse().withStatus(429));
    UUID order = payments.take(broken);
    await().until(() -> !provider.chargesWith(broken).isEmpty());

    jdbc.sql("UPDATE payment SET first_attempt_at = now() - interval '21 hours' WHERE order_id = ?")
        .param(order)
        .update();

    await().untilAsserted(() -> assertThat(statusOf(order)).isEqualTo("NEEDS_REVIEW"));
    int tries = provider.chargesWith(broken).size();
    payments.answersFor(payments.take("pm_card_visa"));
    assertThat(provider.chargesWith(broken)).as("no more tries after that").hasSize(tries);
  }

  private UUID idOf(UUID order) {
    return jdbc.sql("SELECT id FROM payment WHERE order_id = ?")
        .param(order)
        .query(UUID.class)
        .single();
  }

  private String statusOf(UUID order) {
    return jdbc.sql("SELECT status FROM payment WHERE order_id = ?")
        .param(order)
        .query(String.class)
        .single();
  }
}
