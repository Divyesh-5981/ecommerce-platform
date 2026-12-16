package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.Customer;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

/** Plays Inventory and Payment: gives their answers and looks at what Order asks next. */
@IntegrationTest
class OrderSagaIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private RestTestClient client;
  @Autowired private FakeShop shop;
  @Autowired private KafkaProbe kafka;
  @Autowired private MeterRegistry metrics;
  @Autowired private JdbcClient jdbc;

  private Customer alice;
  private UUID order;

  @BeforeEach
  void placeAnOrder() {
    shop.reset();
    alice = Customer.of(client);
    shop.cartOf(alice.token(), item(LAMP, 2));
    shop.catalogSells(product(LAMP, "Lamp", "10.00", "USD"));
    order =
        alice
            .order(newKey(), "20", "USD")
            .expectStatus()
            .isAccepted()
            .returnResult(OrderResponse.class)
            .getResponseBody()
            .id();
  }

  @Test
  void confirmsTheOrderOnceItIsPaidAndTellsEveryone() {
    double before = decided("CONFIRMED");
    answer("StockReserved");
    waitUntil(OrderStatus.STOCK_RESERVED, null);
    assertThat(sent(OrderTopics.PAYMENT_COMMANDS, "TakePayment"))
        .containsExactly(
            "{\"orderId\":\"%s\",\"total\":{\"amount\":20.00,\"currency\":\"USD\"},\"paymentMethod\":\"pm_card_visa\"}"
                .formatted(order));

    answer("PaymentSucceeded");

    waitUntil(OrderStatus.CONFIRMED, null);
    assertThat(sent(OrderTopics.ORDER_EVENTS, "OrderConfirmed"))
        .containsExactly(
            ("{\"orderId\":\"%s\",\"customerId\":\"%s\",\"contactEmail\":\"%s\","
                    + "\"items\":[{\"productId\":\"%s\",\"name\":\"Lamp\",\"quantity\":2,"
                    + "\"total\":{\"amount\":20.00,\"currency\":\"USD\"}}],"
                    + "\"total\":{\"amount\":20.00,\"currency\":\"USD\"}}")
                .formatted(order, alice.id(), Customer.emailOf(alice.id()), LAMP));
    await().untilAsserted(() -> assertThat(decided("CONFIRMED")).isEqualTo(before + 1));
  }

  @Test
  void countsACancelledOrderByItsReason() {
    double before = decided("OUT_OF_STOCK");

    answerAndWait("StockRejected");

    await().untilAsserted(() -> assertThat(decided("OUT_OF_STOCK")).isEqualTo(before + 1));
  }

  @Test
  void measuresHowLongAnOrderWaitsUntilItIsDecided() {
    jdbc.sql("DELETE FROM order_item WHERE order_id <> ?").param(order).update();
    jdbc.sql("DELETE FROM orders WHERE id <> ?").param(order).update();
    jdbc.sql("UPDATE orders SET created_at = now() - interval '1 hour'").update();
    assertThat(oldestUndecidedAge()).isCloseTo(3600.0, within(60.0));

    answerAndWait("StockRejected");

    assertThat(oldestUndecidedAge()).isZero();
  }

  @Test
  void givesTheStockBackBeforeItCallsTheOrderCancelled() {
    answerAndWait("StockReserved");
    answerAndWait("PaymentRefused");
    assertThat(sent(OrderTopics.INVENTORY_COMMANDS, "ReserveStock", "ReleaseStock").getLast())
        .isEqualTo("{\"orderId\":\"" + order + "\"}");

    answer("StockReleased");

    waitUntil(OrderStatus.CANCELLED, CancelReason.PAYMENT_REFUSED);
    expectCancellationToldBecause("PAYMENT_REFUSED");
  }

  @Test
  void cancelsWithoutAPaymentWhenStockIsMissing() {
    answer("StockRejected");

    waitUntil(OrderStatus.CANCELLED, CancelReason.OUT_OF_STOCK);
    expectCancellationToldBecause("OUT_OF_STOCK");
  }

  @Test
  void asksForThePaymentOnceWhenTheSameAnswerArrivesTwice() {
    UUID message = UUID.randomUUID();
    answer(message, "StockReserved");
    answer(message, "StockReserved");
    waitUntil(OrderStatus.STOCK_RESERVED, null);

    answer("PaymentSucceeded");

    waitUntil(OrderStatus.CONFIRMED, null);
    assertThat(sent(OrderTopics.PAYMENT_COMMANDS, "TakePayment")).hasSize(1);
  }

  @ParameterizedTest
  @CsvSource({
    "StockRejected,                                 StockReserved,    CANCELLED",
    "StockReserved,                                 StockRejected,    STOCK_RESERVED",
    "StockReserved,                                 StockReleased,    STOCK_RESERVED",
    "StockReserved PaymentSucceeded,                PaymentRefused,   CONFIRMED",
    "StockReserved PaymentRefused,                  PaymentSucceeded, CANCELLING",
    "StockReserved PaymentRefused StockReleased,    PaymentSucceeded, CANCELLED"
  })
  void neverLeavesTheAllowedPathAndSetsTheWrongAnswerAside(
      String path, String wrong, OrderStatus staysAt) {
    for (String type : path.split(" ")) {
      answerAndWait(type);
    }

    answer(wrong);

    kafka.waitFor(topicOf(wrong) + "-dlt", order, 1);
    assertThat(now().status()).isEqualTo(staysAt);
  }

  @Test
  void setsAnAnswerAboutAnUnknownOrderAside() {
    order = UUID.randomUUID();

    answer("PaymentSucceeded");

    kafka.waitFor(OrderTopics.PAYMENT_EVENTS + "-dlt", order, 1);
  }

  private double decided(String outcome) {
    return metrics.get("orders.decided").tag("outcome", outcome).counter().count();
  }

  private double oldestUndecidedAge() {
    return metrics.get("orders.oldest.undecided.age").gauge().value();
  }

  private void expectCancellationToldBecause(String reason) {
    assertThat(sent(OrderTopics.ORDER_EVENTS, "OrderCancelled"))
        .containsExactly(
            "{\"orderId\":\"%s\",\"customerId\":\"%s\",\"contactEmail\":\"%s\",\"reason\":\"%s\"}"
                .formatted(order, alice.id(), Customer.emailOf(alice.id()), reason));
  }

  /** Kafka keeps no order between two topics, so the next answer must wait for this one. */
  private void answerAndWait(String type) {
    answer(type);
    switch (type) {
      case "StockReserved" -> waitUntil(OrderStatus.STOCK_RESERVED, null);
      case "StockRejected" -> waitUntil(OrderStatus.CANCELLED, CancelReason.OUT_OF_STOCK);
      case "PaymentSucceeded" -> waitUntil(OrderStatus.CONFIRMED, null);
      case "PaymentRefused" -> waitUntil(OrderStatus.CANCELLING, CancelReason.PAYMENT_REFUSED);
      case "StockReleased" -> waitUntil(OrderStatus.CANCELLED, CancelReason.PAYMENT_REFUSED);
      default -> throw new IllegalArgumentException(type);
    }
  }

  private void answer(String type) {
    answer(UUID.randomUUID(), type);
  }

  private void answer(UUID message, String type) {
    kafka.send(topicOf(type), order, message, type, "{\"orderId\": \"" + order + "\"}");
  }

  private static String topicOf(String type) {
    return type.startsWith("Stock") ? OrderTopics.INVENTORY_EVENTS : OrderTopics.PAYMENT_EVENTS;
  }

  private List<String> sent(String topic, String... types) {
    var messages = kafka.waitFor(topic, order, types.length);
    assertThat(messages).extracting(KafkaProbe::typeOf).containsExactly(types);
    return messages.stream().map(message -> message.value()).toList();
  }

  private void waitUntil(OrderStatus status, CancelReason reason) {
    await()
        .untilAsserted(() -> {
          assertThat(now().status()).isEqualTo(status);
          assertThat(now().cancelReason()).isEqualTo(reason);
        });
  }

  private OrderResponse now() {
    return alice.look(order).returnResult(OrderResponse.class).getResponseBody();
  }
}
