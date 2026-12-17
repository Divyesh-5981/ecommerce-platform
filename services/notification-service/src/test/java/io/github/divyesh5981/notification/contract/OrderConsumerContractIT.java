package io.github.divyesh5981.notification.contract;

import static io.github.divyesh5981.support.test.MessageContract.aboutAnOrder;
import static io.github.divyesh5981.support.test.MessageContract.ofType;
import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.V4Interaction.AsynchronousMessage;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.notification.NotificationTopics;
import io.github.divyesh5981.notification.support.IntegrationTest;
import io.github.divyesh5981.notification.support.Mailbox;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What Notification needs from Order. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service", providerType = ProviderType.ASYNCH)
class OrderConsumerContractIT {

  private static final String BUYER = "buyer@example.com";
  private static final String NO_STOCK = "no-stock@example.com";
  private static final String NO_PAYMENT = "no-payment@example.com";

  @Autowired private KafkaProbe kafka;
  @Autowired private Mailbox mailbox;

  @Pact(consumer = "notification-service", provider = "order-service")
  V4Pact orderConfirmed(MessagePactBuilder order) {
    return order
        .expectsToReceive("the news that an order is confirmed")
        .withMetadata(ofType("OrderConfirmed"))
        .withContent(
            aboutAnOrder(body ->
                body.stringMatcher("contactEmail", ".+@.+", BUYER)
                    .minArrayLike(
                        "items",
                        1,
                        item ->
                            item.stringType("name", "Lamp")
                                .integerType("quantity", 2)
                                .object("total", MessageContract::money))
                    .object("total", MessageContract::money)))
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "notification-service", provider = "order-service")
  V4Pact cancelledWithoutStock(MessagePactBuilder order) {
    return cancelled(order, "stock is missing", NO_STOCK, "OUT_OF_STOCK");
  }

  @Pact(consumer = "notification-service", provider = "order-service")
  V4Pact cancelledWithoutPayment(MessagePactBuilder order) {
    return cancelled(order, "the payment was refused", NO_PAYMENT, "PAYMENT_REFUSED");
  }

  @Test
  @PactTestFor(pactMethod = "orderConfirmed")
  void writesWhatWasBought(List<AsynchronousMessage> news) {
    assertThat(emailAfter(news, BUYER)).contains("2 x Lamp: 49.5 USD", "Total: 49.5 USD");
  }

  @Test
  @PactTestFor(pactMethod = "cancelledWithoutStock")
  void writesThatStockIsMissing(List<AsynchronousMessage> news) {
    assertThat(emailAfter(news, NO_STOCK)).contains("out of stock");
  }

  @Test
  @PactTestFor(pactMethod = "cancelledWithoutPayment")
  void writesThatThePaymentWasRefused(List<AsynchronousMessage> news) {
    assertThat(emailAfter(news, NO_PAYMENT)).contains("Your payment was refused");
  }

  private String emailAfter(List<AsynchronousMessage> news, String address) {
    MessageContract.send(kafka, NotificationTopics.ORDER_EVENTS, UUID.randomUUID(), news);
    return mailbox.waitForEmailTo(address).text();
  }

  /** The reason decides what we write, so the exact word is part of the contract. */
  private static V4Pact cancelled(
      MessagePactBuilder order, String why, String address, String reason) {
    return order
        .expectsToReceive("the news that an order is cancelled, because " + why)
        .withMetadata(ofType("OrderCancelled"))
        .withContent(
            aboutAnOrder(body ->
                body.stringMatcher("contactEmail", ".+@.+", address).stringValue("reason", reason)))
        .toPact(V4Pact.class);
  }
}
