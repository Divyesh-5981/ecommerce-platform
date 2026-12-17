package io.github.divyesh5981.order.contract;

import static io.github.divyesh5981.support.test.MessageContract.aboutAnOrder;
import static io.github.divyesh5981.support.test.MessageContract.ofType;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.order.support.OrderInProgress;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What Order needs from Payment. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "payment-service", providerType = ProviderType.ASYNCH)
class PaymentConsumerContractIT {

  @Autowired private KafkaProbe kafka;
  @Autowired private OrderInProgress order;

  @BeforeEach
  void placeAnOrder() {
    order.place();
    order.reserveStock();
  }

  @Pact(consumer = "order-service", provider = "payment-service")
  V4Pact paymentSucceeded(MessagePactBuilder payment) {
    return news(payment, "the news that an order is paid", "PaymentSucceeded");
  }

  @Pact(consumer = "order-service", provider = "payment-service")
  V4Pact paymentRefused(MessagePactBuilder payment) {
    return news(payment, "the news that a payment was refused", "PaymentRefused");
  }

  @Test
  @PactTestFor(pactMethod = "paymentSucceeded")
  void confirmsAPaidOrder(List<AsynchronousMessage> news) {
    MessageContract.send(kafka, OrderTopics.PAYMENT_EVENTS, order.id(), news);

    order.waitUntil("CONFIRMED");
  }

  @Test
  @PactTestFor(pactMethod = "paymentRefused")
  void startsToCancelWhenThePaymentIsRefused(List<AsynchronousMessage> news) {
    MessageContract.send(kafka, OrderTopics.PAYMENT_EVENTS, order.id(), news);

    order.waitUntil("CANCELLING");
  }

  private static V4Pact news(MessagePactBuilder sender, String description, String type) {
    return sender
        .expectsToReceive(description)
        .withMetadata(ofType(type))
        .withContent(aboutAnOrder())
        .toPact(V4Pact.class);
  }
}
