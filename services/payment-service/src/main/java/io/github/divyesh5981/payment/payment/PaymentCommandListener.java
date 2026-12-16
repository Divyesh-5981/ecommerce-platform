package io.github.divyesh5981.payment.payment;

import io.github.divyesh5981.payment.PaymentTopics;
import io.github.divyesh5981.support.messaging.Inbox;
import io.github.divyesh5981.support.messaging.MessageHandlers;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentCommandListener {

  private final Inbox inbox;
  private final MessageHandlers handlers;

  PaymentCommandListener(Inbox inbox, PaymentService payments) {
    this.inbox = inbox;
    this.handlers = new MessageHandlers().on(TakePayment.class, payments::accept);
  }

  @KafkaListener(topics = PaymentTopics.COMMANDS)
  void receive(ConsumerRecord<String, String> message) {
    inbox.handleOnce(message, handlers);
  }
}
