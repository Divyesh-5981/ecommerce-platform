package io.github.divyesh5981.order.cart;

import java.util.UUID;

public record CartItem(UUID productId, int quantity) {}
