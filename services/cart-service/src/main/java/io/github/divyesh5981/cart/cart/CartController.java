package io.github.divyesh5981.cart.cart;

import static io.github.divyesh5981.cart.CartErrorCode.CART_FULL;
import static io.github.divyesh5981.cart.CartErrorCode.CATALOG_UNAVAILABLE;
import static io.github.divyesh5981.cart.CartErrorCode.PRODUCT_NOT_FOUND;

import io.github.divyesh5981.cart.FailsWith;
import io.github.divyesh5981.support.security.CustomerId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/cart", version = "v1")
class CartController {

  private final CartService carts;

  CartController(CartService carts) {
    this.carts = carts;
  }

  @GetMapping
  CartResponse view(CustomerId customer) {
    return carts.view(customer);
  }

  /** Only what the cart itself knows. It answers even when Catalog is down. */
  @GetMapping("/items")
  List<CartItem> items(CustomerId customer) {
    return carts.items(customer);
  }

  @PutMapping("/items/{productId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @FailsWith({PRODUCT_NOT_FOUND, CART_FULL, CATALOG_UNAVAILABLE})
  void setQuantity(
      CustomerId customer,
      @PathVariable UUID productId,
      @Valid @RequestBody SetQuantityRequest request) {
    carts.setQuantity(customer, productId, request.quantity());
  }

  @DeleteMapping("/items/{productId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void remove(CustomerId customer, @PathVariable UUID productId) {
    carts.remove(customer, productId);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void clear(CustomerId customer) {
    carts.clear(customer);
  }
}
