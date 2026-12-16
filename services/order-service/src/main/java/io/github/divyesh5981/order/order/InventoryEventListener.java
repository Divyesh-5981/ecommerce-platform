package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.support.messaging.Inbox;
import io.github.divyesh5981.support.messaging.MessageHandlers;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class InventoryEventListener {

  private final Inbox inbox;
  private final MessageHandlers handlers;

  InventoryEventListener(Inbox inbox, OrderService orders) {
    this.inbox = inbox;
    this.handlers =
        new MessageHandlers()
            .on(StockReserved.class, orders::stockReserved)
            .on(StockRejected.class, orders::stockRejected)
            .on(StockReleased.class, orders::stockReleased);
  }

  @KafkaListener(topics = OrderTopics.INVENTORY_EVENTS)
  void receive(ConsumerRecord<String, String> message) {
    inbox.handleOnce(message, handlers);
  }
}
