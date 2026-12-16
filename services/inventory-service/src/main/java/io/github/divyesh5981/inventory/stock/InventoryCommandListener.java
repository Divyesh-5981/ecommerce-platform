package io.github.divyesh5981.inventory.stock;

import io.github.divyesh5981.inventory.InventoryTopics;
import io.github.divyesh5981.support.messaging.Inbox;
import io.github.divyesh5981.support.messaging.MessageHandlers;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class InventoryCommandListener {

  private final Inbox inbox;
  private final MessageHandlers handlers;

  InventoryCommandListener(Inbox inbox, ReservationService reservations) {
    this.inbox = inbox;
    this.handlers =
        new MessageHandlers()
            .on(ReserveStock.class, reservations::reserve)
            .on(ReleaseStock.class, reservations::release);
  }

  @KafkaListener(topics = InventoryTopics.COMMANDS)
  void receive(ConsumerRecord<String, String> message) {
    inbox.handleOnce(message, handlers);
  }
}
