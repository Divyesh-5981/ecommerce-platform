package io.github.divyesh5981.payment.payment;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static io.github.divyesh5981.support.test.KafkaProbe.headers;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.payment.support.FakeProvider;
import io.github.divyesh5981.payment.support.IntegrationTest;
import io.github.divyesh5981.payment.support.PaymentRequests;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class TakePaymentIT {

  @Autowired private KafkaProbe kafka;
  @Autowired private FakeProvider provider;
  @Autowired private JdbcClient jdbc;
  @Autowired private RestTestClient client;

  private PaymentRequests payments;

  @BeforeEach
  void connectToPayment() {
    payments = new PaymentRequests(kafka);
  }

  @Test
  void takesTheMoneyAndRemembersTheReferenceOfTheProvider() {
    UUID order = payments.take("pm_card_visa");

    assertThat(payments.answersFor(order)).containsExactly("PaymentSucceeded");
    assertThat(
            jdbc.sql("SELECT provider_reference = 'ch_' || id FROM payment WHERE order_id = ?")
                .param(order)
                .query(Boolean.class)
                .single())
        .isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"pm_card_visa_chargeDeclined", "pm_does_not_exist"})
  void saysNoWhenTheProviderClearlySaysNo(String card) {
    UUID order = payments.take(card);

    assertThat(payments.answersFor(order)).containsExactly("PaymentRefused");
  }

  @ParameterizedTest
  @CsvSource({"49.00, USD, 4900", "49, USD, 4900", "4900, JPY, 4900", "1.234, KWD, 1234"})
  void sendsTheAmountInTheSmallestUnitOfTheCurrency(String amount, String currency, long units) {
    String card = provider.cardWithTrouble();

    payments.answersFor(payments.take(card, amount, currency));

    LoggedRequest charge = provider.chargesWith(card).getFirst();
    assertThat(charge.getBodyAsString())
        .isEqualTo(
            "{\"amount\":%d,\"currency\":\"%s\",\"paymentMethod\":\"%s\"}"
                .formatted(units, currency, card));
    assertThat(charge.getHeader("Authorization")).isEqualTo("Bearer test-key");
  }

  @Test
  void everyTryAndTheAnswerBelongToTheTraceOfTheOrder() {
    String trace = "4bf92f3577b34da6a3ce929d0e0e4736";
    String card = provider.cardWithTrouble(aResponse().withStatus(503));

    UUID order = payments.takeAsPartOf("00-" + trace + "-00f067aa0ba902b7-01", card);

    assertThat(headers(kafka.waitFor(PaymentTopics.EVENTS, order, 1).getFirst(), "traceparent"))
        .singleElement()
        .asString()
        .contains(trace);
    assertThat(provider.chargesWith(card))
        .hasSizeGreaterThan(1)
        .allSatisfy(charge -> assertThat(charge.getHeader("traceparent")).contains(trace));
  }

  @Test
  void chargesOnceWhenTheSameMessageArrivesTwice() {
    String card = provider.cardWithTrouble();
    UUID order = UUID.randomUUID();
    UUID message = UUID.randomUUID();

    payments.send(order, message, card, "49.00", "USD");
    payments.send(order, message, card, "49.00", "USD");
    payments.send(order, UUID.randomUUID(), card, "-1", "USD");

    payments.waitForDeadLetter(order);
    assertThat(payments.answersFor(order)).containsExactly("PaymentSucceeded");
    assertThat(provider.chargesWith(card)).hasSize(1);
  }

  @Test
  void neverTakesASecondPaymentForTheSameOrder() {
    String card = provider.cardWithTrouble();
    UUID order = payments.take(card);

    payments.send(order, UUID.randomUUID(), card, "49.00", "USD");

    payments.waitForDeadLetter(order);
    assertThat(payments.answersFor(order)).containsExactly("PaymentSucceeded");
    assertThat(provider.chargesWith(card)).hasSize(1);
  }

  @ParameterizedTest
  @CsvSource({"0, USD", "-5.00, USD", "1.005, USD", "5.00, XXXX"})
  void setsAnAmountAsideThatNobodyCanPay(String amount, String currency) {
    UUID order = payments.take("pm_card_visa", amount, currency);

    payments.waitForDeadLetter(order);
  }

  @Test
  void hasNoPublicEndpoints() {
    client.get().uri("/api/v1/payments").exchange().expectStatus().isUnauthorized();
  }
}
