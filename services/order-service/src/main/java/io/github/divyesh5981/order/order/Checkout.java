package io.github.divyesh5981.order.order;

import io.github.divyesh5981.support.security.CustomerId;
import org.jspecify.annotations.Nullable;

/** What the customer agreed to when they clicked Buy. */
record Checkout(
    CustomerId customer,
    String idempotencyKey,
    String contactEmail,
    Amount expectedTotal,
    String paymentMethod,
    @Nullable DeliveryAddress deliveryAddress) {}
