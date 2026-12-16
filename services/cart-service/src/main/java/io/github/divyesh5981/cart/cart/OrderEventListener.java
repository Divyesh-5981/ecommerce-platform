package io.github.divyesh5981.cart.cart;

import io.github.divyesh5981.cart.CartTopics;
import io.github.divyesh5981.support.messaging.MessageDispatcher;
import io.github.divyesh5981.support.messaging.MessageHandlers;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class OrderEventListener {

  private final MessageDispatcher dispatcher;
  private final MessageHandlers handlers;

  OrderEventListener(MessageDispatcher dispatcher, CartStore carts) {
    this.dispatcher = dispatcher;
    this.handlers = new MessageHandlers().on(OrderConfirmed.class, carts::takeOut);
  }

  @KafkaListener(topics = CartTopics.ORDER_EVENTS)
  void receive(ConsumerRecord<String, String> message) {
    dispatcher.dispatch(message, handlers);
  }
}
