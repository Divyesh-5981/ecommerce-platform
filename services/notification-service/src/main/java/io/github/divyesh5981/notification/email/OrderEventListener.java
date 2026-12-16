package io.github.divyesh5981.notification.email;

import io.github.divyesh5981.notification.NotificationTopics;
import io.github.divyesh5981.support.messaging.Inbox;
import io.github.divyesh5981.support.messaging.MessageHandlers;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Sends first and remembers second. A crash in between sends the email twice, because the mail
 * server cannot recognise a repeat. The other way round, the email could be lost.
 */
@Component
class OrderEventListener {

  private final Inbox inbox;
  private final MessageHandlers handlers;

  OrderEventListener(Inbox inbox, OrderEmails emails) {
    this.inbox = inbox;
    this.handlers =
        new MessageHandlers()
            .on(OrderConfirmed.class, emails::confirmed)
            .on(OrderCancelled.class, emails::cancelled);
  }

  @KafkaListener(topics = NotificationTopics.ORDER_EVENTS)
  void receive(ConsumerRecord<String, String> message) {
    inbox.handleOnce(message, handlers);
  }
}
