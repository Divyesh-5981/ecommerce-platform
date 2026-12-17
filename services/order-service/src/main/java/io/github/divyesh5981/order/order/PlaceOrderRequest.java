package io.github.divyesh5981.order.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.jspecify.annotations.Nullable;

/**
 * @param expectedTotal what the customer saw. We never charge a different amount
 * @param paymentMethod the reference that the payment provider gave to the browser. The prefix
 *     keeps card numbers out
 * @param deliveryAddress optional, because callers from before do not send one
 */
record PlaceOrderRequest(
    @NotNull @Valid Amount expectedTotal,
    @NotNull
        @Pattern(
            regexp = "^pm_[A-Za-z0-9_]{1,97}$",
            message = "must be a reference such as pm_card_visa, never a card number")
        String paymentMethod,
    @Valid @Nullable DeliveryAddress deliveryAddress) {}
