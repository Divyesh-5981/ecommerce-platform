package io.github.divyesh5981.inventory.stock;

import java.util.UUID;

record AvailabilityResponse(UUID productId, Availability availability) {}
