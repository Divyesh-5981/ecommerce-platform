package io.github.divyesh5981.payment.contract;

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
import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.payment.support.IntegrationTest;
import io.github.divyesh5981.payment.support.PaymentRequests;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What Payment needs from Order. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "order-service", providerType = ProviderType.ASYNCH)
class OrderConsumerContractIT {

  @Autowired private KafkaProbe kafka;

  @Pact(consumer = "payment-service", provider = "order-service")
  V4Pact takePayment(MessagePactBuilder order) {
    return order
        .expectsToReceive("the command to take a payment")
        .withMetadata(ofType("TakePayment"))
        .withContent(
            aboutAnOrder(body ->
                body.object("total", MessageContract::money)
                    .stringType("paymentMethod", "pm_card_visa")))
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "takePayment")
  void takesThePaymentThatOrderAsksFor(List<AsynchronousMessage> command) {
    UUID order = UUID.randomUUID();

    MessageContract.send(kafka, PaymentTopics.COMMANDS, order, command);

    assertThat(new PaymentRequests(kafka).answersFor(order)).containsExactly("PaymentSucceeded");
  }
}
