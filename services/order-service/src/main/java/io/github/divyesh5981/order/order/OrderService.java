package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.support.messaging.Outbox;
import io.github.divyesh5981.support.security.CustomerId;
import io.github.divyesh5981.support.web.PageResponse;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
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

  OrderService(OrderRepository orders, Outbox outbox) {
    this.orders = orders;
    this.outbox = outbox;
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

  Optional<OrderResponse> findByKey(CustomerId customer, String key) {
    return orders.findByCustomerIdAndIdempotencyKey(customer.value(), key).map(OrderResponse::from);
  }

  /**
   * Saves the order and the message to Inventory together: both or none.
   *
   * @throws KeyAlreadyUsedException if the customer already has an order with this key
   */
  @Transactional
  OrderResponse create(CustomerId customer, String key, PricedCart cart) {
    CustomerOrder order = insert(new CustomerOrder(customer.value(), key, cart));
    outbox.add(OrderTopics.INVENTORY_COMMANDS, order.getId(), ReserveStock.forOrder(order));
    return OrderResponse.from(order);
  }

  @Transactional
  void stockReserved(StockReserved event) {
    require(event.orderId()).stockReserved();
  }

  @Transactional
  void stockRejected(StockRejected event) {
    require(event.orderId()).cancel(CancelReason.OUT_OF_STOCK);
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
