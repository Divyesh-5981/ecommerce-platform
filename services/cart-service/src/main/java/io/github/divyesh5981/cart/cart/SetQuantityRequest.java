package io.github.divyesh5981.cart.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

record SetQuantityRequest(@NotNull @Min(1) @Max(99) Integer quantity) {}
