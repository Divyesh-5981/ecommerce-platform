package io.github.divyesh5981.order.order;

import java.util.UUID;

/** Something for our own logs and metrics. Other services get their own messages. */
record OrderMoved(UUID id, OrderStatus status, CancelReason cancelReason) {}
