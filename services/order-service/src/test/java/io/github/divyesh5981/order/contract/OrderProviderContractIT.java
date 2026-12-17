package io.github.divyesh5981.order.contract;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import au.com.dius.pact.provider.spring.spring7.PactVerificationSpring7Provider;
import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.order.support.OrderInProgress;
import io.github.divyesh5981.support.test.MessageContract;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** Order keeps what it promised to the services that listen to it. */
@IntegrationTest
@Provider("order-service")
@PactFolder("../../contracts")
class OrderProviderContractIT {

  @Autowired private OrderInProgress order;

  @BeforeEach
  void placeAnOrder(PactVerificationContext contract) {
    contract.setTarget(new MessageTestTarget(List.of(getClass().getPackageName())));
    order.place();
  }

  @TestTemplate
  @ExtendWith(PactVerificationSpring7Provider.class)
  void keepsTheContract(PactVerificationContext contract) {
    contract.verifyInteraction();
  }

  @PactVerifyProvider("the command to reserve stock")
  MessageAndMetadata reserveStock() {
    return sent(OrderTopics.INVENTORY_COMMANDS, 1);
  }

  @PactVerifyProvider("the command to take a payment")
  MessageAndMetadata takePayment() {
    order.reserveStock();
    return sent(OrderTopics.PAYMENT_COMMANDS, 1);
  }

  @PactVerifyProvider("the command to give stock back")
  MessageAndMetadata releaseStock() {
    order.reserveStock();
    order.refusePayment();
    return sent(OrderTopics.INVENTORY_COMMANDS, 2);
  }

  @PactVerifyProvider("the news that an order is confirmed")
  MessageAndMetadata orderConfirmed() {
    order.reserveStock();
    order.confirmPayment();
    return sent(OrderTopics.ORDER_EVENTS, 1);
  }

  @PactVerifyProvider("the news that an order is cancelled, because stock is missing")
  MessageAndMetadata cancelledWithoutStock() {
    order.rejectStock();
    return sent(OrderTopics.ORDER_EVENTS, 1);
  }

  @PactVerifyProvider("the news that an order is cancelled, because the payment was refused")
  MessageAndMetadata cancelledWithoutPayment() {
    order.reserveStock();
    order.refusePayment();
    order.giveStockBack();
    return sent(OrderTopics.ORDER_EVENTS, 1);
  }

  private MessageAndMetadata sent(String topic, int number) {
    return MessageContract.asSent(order.sent(topic, number));
  }
}
