package io.github.divyesh5981.payment.support;

import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.tracing.Traces;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Talks to Payment the way Order does: a command goes in, an event comes out. */
public record PaymentRequests(KafkaProbe kafka) {

  public UUID take(String card) {
    return take(card, "49.00", "USD");
  }

  public UUID take(String card, String amount, String currency) {
    UUID order = UUID.randomUUID();
    send(order, UUID.randomUUID(), card, amount, currency);
    return order;
  }

  public UUID takeAsPartOf(String traceparent, String card) {
    UUID order = UUID.randomUUID();
    send(order, UUID.randomUUID(), card, "49.00", "USD", Map.of(Traces.HEADER, traceparent));
    return order;
  }

  public void send(UUID order, UUID message, String card, String amount, String currency) {
    send(order, message, card, amount, currency, Map.of());
  }

  private void send(
      UUID order,
      UUID message,
      String card,
      String amount,
      String currency,
      Map<String, String> moreHeaders) {
    kafka.send(
        PaymentTopics.COMMANDS,
        order,
        message,
        "TakePayment",
        """
        {"orderId": "%s", "total": {"amount": %s, "currency": "%s"}, "paymentMethod": "%s"}
        """
            .formatted(order, amount, currency, card),
        moreHeaders);
  }

  public List<String> answersFor(UUID order) {
    return kafka.waitFor(PaymentTopics.EVENTS, order, 1).stream().map(KafkaProbe::typeOf).toList();
  }

  public void waitForDeadLetter(UUID order) {
    kafka.waitFor(PaymentTopics.COMMANDS + "-dlt", order, 1);
  }
}
