package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.support.messaging.Outbox;
import io.github.divyesh5981.support.security.CustomerId;
import io.github.divyesh5981.support.web.PageResponse;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class OrderService {

  private static final Sort NEWEST_FIRST = Sort.by("createdAt", "id").descending();
  private static final String ONE_ORDER_PER_KEY = "uk_orders_customer_key";

  private final OrderRepository orders;
  private final Outbox outbox;
  private final ApplicationEventPublisher events;

  OrderService(OrderRepository orders, Outbox outbox, ApplicationEventPublisher events) {
    this.orders = orders;
    this.outbox = outbox;
    this.events = events;
  }

  PageResponse<OrderSummary> list(CustomerId customer, int page, int size) {
    return PageResponse.from(
        orders
            .findByCustomerId(customer.value(), PageRequest.of(page, size, NEWEST_FIRST))
            .map(OrderSummary::from));
  }

  OrderResponse find(CustomerId customer, UUID id) {
    return orders
        .findByIdAndCustomerId(id, customer.value())
        .map(OrderResponse::from)
        .orElseThrow(OrderNotFoundException::new);
  }

  /** Empty if the customer never used this key. Refuses a key that belongs to another request. */
  Optional<OrderResponse> findEarlierResultOf(Checkout checkout) {
    Optional<CustomerOrder> order =
        orders.findByCustomerIdAndIdempotencyKey(
            checkout.customer().value(), checkout.idempotencyKey());
    if (order.isPresent() && !order.get().cameFrom(checkout)) {
      throw OrderRefusedException.keyReused();
    }
    return order.map(OrderResponse::from);
  }

  /**
   * Saves the order and the message to Inventory together: both or none.
   *
   * @throws KeyAlreadyUsedException if the customer already has an order with this key
   */
  @Transactional
  OrderResponse create(Checkout checkout, PricedCart cart) {
    CustomerOrder order = insert(new CustomerOrder(checkout, cart));
    tell(OrderTopics.INVENTORY_COMMANDS, order, ReserveStock.forOrder(order));
    return OrderResponse.from(order);
  }

  @Transactional
  void stockReserved(StockReserved event) {
    CustomerOrder order = require(event.orderId());
    order.stockReserved();
    tell(OrderTopics.PAYMENT_COMMANDS, order, TakePayment.forOrder(order));
  }

  @Transactional
  void stockRejected(StockRejected event) {
    CustomerOrder order = require(event.orderId());
    order.stockRejected();
    tell(OrderTopics.ORDER_EVENTS, order, OrderCancelled.from(order));
  }

  @Transactional
  void paymentSucceeded(PaymentSucceeded event) {
    CustomerOrder order = require(event.orderId());
    order.paymentSucceeded();
    tell(OrderTopics.ORDER_EVENTS, order, OrderConfirmed.from(order));
  }

  @Transactional
  void paymentRefused(PaymentRefused event) {
    CustomerOrder order = require(event.orderId());
    order.paymentRefused();
    tell(OrderTopics.INVENTORY_COMMANDS, order, new ReleaseStock(order.getId()));
  }

  @Transactional
  void stockReleased(StockReleased event) {
    CustomerOrder order = require(event.orderId());
    order.stockReleased();
    tell(OrderTopics.ORDER_EVENTS, order, OrderCancelled.from(order));
  }

  /** Every step of an order ends here: another service must act, and we write it down. */
  private void tell(String topic, CustomerOrder order, Object message) {
    outbox.add(topic, order.getId(), message);
    events.publishEvent(new OrderMoved(order.getId(), order.getStatus(), order.getCancelReason()));
  }

  private CustomerOrder insert(CustomerOrder order) {
    try {
      return orders.saveAndFlush(order);
    } catch (DataIntegrityViolationException exception) {
      if (exception.getCause() instanceof ConstraintViolationException violation
          && ONE_ORDER_PER_KEY.equals(violation.getConstraintName())) {
        throw new KeyAlreadyUsedException(exception);
      }
      throw exception;
    }
  }

  private CustomerOrder require(UUID id) {
    return orders
        .findById(id)
        .orElseThrow(() -> new IllegalStateException("An event names the unknown order " + id));
  }
}
