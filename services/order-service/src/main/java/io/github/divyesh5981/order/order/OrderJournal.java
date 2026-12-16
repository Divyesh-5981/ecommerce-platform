package io.github.divyesh5981.order.order;

import io.github.divyesh5981.support.metrics.OldestWaiting;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.OffsetDateTime;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Writes down what happens to orders, in the log and in the metrics. */
@Component
class OrderJournal implements MeterBinder {

  private static final Logger log = LoggerFactory.getLogger(OrderJournal.class);

  private final MeterRegistry metrics;
  private final JdbcClient jdbc;

  OrderJournal(MeterRegistry metrics, JdbcClient jdbc) {
    this.metrics = metrics;
    this.jdbc = jdbc;
  }

  /** Runs after the commit, so a step that was rolled back is never counted. */
  @TransactionalEventListener
  void write(OrderMoved order) {
    if (order.cancelReason() == null) {
      log.info("Order {} is {}", order.id(), order.status());
    } else {
      log.info("Order {} is {}: {}", order.id(), order.status(), order.cancelReason());
    }
    switch (order.status()) {
      case CONFIRMED -> decided(order.status().name()).increment();
      case CANCELLED -> decided(order.cancelReason().name()).increment();
      case PENDING, STOCK_RESERVED, CANCELLING -> {}
    }
  }

  @Override
  public void bindTo(MeterRegistry registry) {
    // From zero on, because Prometheus cannot see an increase in a number that was not there.
    decided(OrderStatus.CONFIRMED.name());
    Arrays.stream(CancelReason.values()).map(Enum::name).forEach(this::decided);
    OldestWaiting.gauge(
            "orders.oldest.undecided.age",
            "How long an order has been waiting for its result",
            () ->
                jdbc.sql(
                        """
                        SELECT created_at FROM orders
                        WHERE status NOT IN ('CONFIRMED', 'CANCELLED')
                        ORDER BY created_at
                        LIMIT 1
                        """)
                    .query(OffsetDateTime.class)
                    .optional()
                    .map(OffsetDateTime::toInstant))
        .bindTo(registry);
  }

  private Counter decided(String outcome) {
    return metrics.counter("orders.decided", "outcome", outcome);
  }
}
