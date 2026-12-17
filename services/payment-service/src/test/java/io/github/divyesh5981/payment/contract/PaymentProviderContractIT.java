package io.github.divyesh5981.payment.contract;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.payment.support.IntegrationTest;
import io.github.divyesh5981.payment.support.PaymentRequests;
import io.github.divyesh5981.support.test.KafkaProbe;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** Payment keeps what it promised to the services that listen to it. */
@IntegrationTest
@Provider("payment-service")
@PactFolder("../../contracts")
class PaymentProviderContractIT {

  @Autowired private KafkaProbe kafka;

  @BeforeEach
  void readOurMessages(PactVerificationContext contract) {
    contract.setTarget(new MessageTestTarget(List.of(getClass().getPackageName())));
  }

  @TestTemplate
  @ExtendWith(PactVerificationSpring7Provider.class)
  void keepsTheContract(PactVerificationContext contract) {
    contract.verifyInteraction();
  }

  @PactVerifyProvider("the news that an order is paid")
  MessageAndMetadata paymentSucceeded() {
    return answerTo("pm_card_visa");
  }

  @PactVerifyProvider("the news that a payment was refused")
  MessageAndMetadata paymentRefused() {
    return answerTo("pm_card_visa_chargeDeclined");
  }

  private MessageAndMetadata answerTo(String card) {
    UUID order = new PaymentRequests(kafka).take(card);
    return MessageContract.asSent(kafka.waitFor(PaymentTopics.EVENTS, order, 1).getFirst());
  }
}
