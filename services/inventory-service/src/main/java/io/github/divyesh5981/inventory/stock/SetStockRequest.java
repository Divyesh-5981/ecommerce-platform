package io.github.divyesh5981.inventory.stock;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

record SetStockRequest(@NotNull @Min(0) @Max(1_000_000) Integer onHand) {}
