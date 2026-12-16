package io.github.divyesh5981.order.cart;

import java.util.List;
import org.springframework.web.service.annotation.GetExchange;

interface CartClient {

  @GetExchange("/api/v1/cart/items")
  List<CartItem> items();
}
