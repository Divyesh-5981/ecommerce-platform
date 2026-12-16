package io.github.divyesh5981.order.cart;

import io.github.divyesh5981.support.http.ServiceCalls;
import io.github.divyesh5981.support.http.ServiceCallsFactory;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CustomerCart {

  private final CartClient client;
  private final ServiceCalls cart;

  CustomerCart(CartClient client, ServiceCallsFactory calls) {
    this.client = client;
    this.cart = calls.to(CartClientConfiguration.CART);
  }

  /** The cart of the customer whose request we are handling. */
  public List<CartItem> items() {
    return cart.ask(client::items, CartUnavailableException::new);
  }
}
