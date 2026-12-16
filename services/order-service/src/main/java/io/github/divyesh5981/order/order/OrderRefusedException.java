package io.github.divyesh5981.order.order;

import io.github.divyesh5981.order.OrderErrorCode;
import io.github.divyesh5981.support.error.ApiException;

class OrderRefusedException extends ApiException {

  private OrderRefusedException(OrderErrorCode code, String detail) {
    super(code, detail);
  }

  static OrderRefusedException cartEmpty() {
    return new OrderRefusedException(OrderErrorCode.CART_EMPTY, "There is nothing in your cart");
  }

  static OrderRefusedException notForSale() {
    return new OrderRefusedException(
        OrderErrorCode.PRODUCT_NOT_FOR_SALE,
        "Something in your cart is no longer for sale. Look at your cart and try again");
  }

  static OrderRefusedException mixedCurrencies() {
    return new OrderRefusedException(
        OrderErrorCode.MIXED_CURRENCIES, "One order can only have prices in one currency");
  }

  static OrderRefusedException priceChanged(Money total) {
    return new OrderRefusedException(OrderErrorCode.PRICE_CHANGED, "The total is now " + total);
  }

  static OrderRefusedException emailNotVerified() {
    return new OrderRefusedException(
        OrderErrorCode.EMAIL_NOT_VERIFIED,
        "Your account needs a verified email address, so we can tell you how your order goes");
  }

  static OrderRefusedException keyReused() {
    return new OrderRefusedException(
        OrderErrorCode.IDEMPOTENCY_KEY_REUSED,
        "This Idempotency-Key belongs to a different order. Use a new key");
  }
}
