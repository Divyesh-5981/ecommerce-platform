package io.github.divyesh5981.order.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/** The total that the customer saw. We never charge a different one. */
record PlaceOrderRequest(@NotNull @Valid Amount expectedTotal) {}
