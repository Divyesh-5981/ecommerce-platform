package io.github.divyesh5981.inventory.stock;

import java.util.List;
import java.util.UUID;

record StockRejected(UUID orderId, List<UUID> missingProductIds) {}
