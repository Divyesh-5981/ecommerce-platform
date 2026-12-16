package io.github.divyesh5981.order.order;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import java.util.UUID;

/** Keeps the name and price of that day. A later change in Catalog must not change old orders. */
@Embeddable
record OrderItem(
    UUID productId,
    String productName,
    int quantity,
    @Embedded
        @AttributeOverride(name = "amount", column = @Column(name = "price_amount"))
        @AttributeOverride(name = "currency", column = @Column(name = "price_currency"))
        Money price) {

  Money total() {
    return price.times(quantity);
  }
}
