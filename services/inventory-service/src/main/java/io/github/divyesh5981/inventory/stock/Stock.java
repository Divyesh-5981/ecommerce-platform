package io.github.divyesh5981.inventory.stock;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Has no version, because every change locks the row first. */
@Entity
class Stock {

  @Id private UUID productId;

  private int onHand;
  private int reserved;

  protected Stock() {}

  boolean has(int quantity) {
    return quantity <= free();
  }

  void reserve(int quantity) {
    if (!has(quantity)) {
      throw new IllegalStateException("Only " + free() + " of " + productId + " are free");
    }
    reserved += quantity;
  }

  void release(int quantity) {
    if (quantity > reserved) {
      throw new IllegalStateException("Only " + reserved + " of " + productId + " are reserved");
    }
    reserved -= quantity;
  }

  void setOnHand(int onHand) {
    if (onHand < reserved) {
      throw new StockBelowReservedException(reserved);
    }
    this.onHand = onHand;
  }

  int free() {
    return onHand - reserved;
  }

  UUID getProductId() {
    return productId;
  }

  int getOnHand() {
    return onHand;
  }

  int getReserved() {
    return reserved;
  }
}
