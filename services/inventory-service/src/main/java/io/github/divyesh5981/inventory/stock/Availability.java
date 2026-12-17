package io.github.divyesh5981.inventory.stock;

/** Never the exact number, because competitors read this too. */
enum Availability {
  IN_STOCK,
  LOW,
  OUT;

  private static final int LOW_FROM = 5;

  static Availability of(int free) {
    if (free <= 0) {
      return OUT;
    }
    return free <= LOW_FROM ? LOW : IN_STOCK;
  }
}
