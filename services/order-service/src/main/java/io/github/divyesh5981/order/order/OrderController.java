package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.OrderErrorCode.CART_EMPTY;
import static io.github.divyesh5981.order.OrderErrorCode.CART_UNAVAILABLE;
import static io.github.divyesh5981.order.OrderErrorCode.CATALOG_UNAVAILABLE;
import static io.github.divyesh5981.order.OrderErrorCode.EMAIL_NOT_VERIFIED;
import static io.github.divyesh5981.order.OrderErrorCode.IDEMPOTENCY_KEY_REUSED;
import static io.github.divyesh5981.order.OrderErrorCode.MIXED_CURRENCIES;
import static io.github.divyesh5981.order.OrderErrorCode.ORDER_NOT_FOUND;
import static io.github.divyesh5981.order.OrderErrorCode.PRICE_CHANGED;
import static io.github.divyesh5981.order.OrderErrorCode.PRODUCT_NOT_FOR_SALE;

import io.github.divyesh5981.order.FailsWith;
import io.github.divyesh5981.support.security.CustomerId;
import io.github.divyesh5981.support.web.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/{version}/orders", version = "v1")
class OrderController {

  private final OrderPlacement placement;
  private final OrderService orders;

  OrderController(OrderPlacement placement, OrderService orders) {
    this.placement = placement;
    this.orders = orders;
  }

  /** Accepted and not created, because Inventory has not decided yet. */
  @PostMapping
  @ResponseStatus(HttpStatus.ACCEPTED)
  @FailsWith({
    CART_EMPTY,
    PRODUCT_NOT_FOR_SALE,
    MIXED_CURRENCIES,
    PRICE_CHANGED,
    EMAIL_NOT_VERIFIED,
    IDEMPOTENCY_KEY_REUSED,
    CART_UNAVAILABLE,
    CATALOG_UNAVAILABLE
  })
  ResponseEntity<OrderResponse> place(
      CustomerId customer,
      JwtAuthenticationToken login,
      @RequestHeader("Idempotency-Key")
          @Pattern(
              regexp = "^[A-Za-z0-9_-]{16,100}$",
              message = "must be 16 to 100 letters, digits, hyphens or underscores")
          String key,
      @Valid @RequestBody PlaceOrderRequest request,
      HttpServletRequest http) {
    var checkout =
        new Checkout(
            customer,
            key,
            ContactEmail.of(login.getToken()),
            request.expectedTotal(),
            request.paymentMethod(),
            request.deliveryAddress());
    OrderResponse order = placement.place(checkout);
    URI location = URI.create(http.getRequestURI() + "/" + order.id());
    return ResponseEntity.accepted().location(location).body(order);
  }

  @GetMapping
  PageResponse<OrderSummary> list(
      CustomerId customer,
      @RequestParam(defaultValue = "0") @Min(0) @Max(1_000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return orders.list(customer, page, size);
  }

  @GetMapping("/{id}")
  @FailsWith(ORDER_NOT_FOUND)
  OrderResponse find(CustomerId customer, @PathVariable UUID id) {
    return orders.find(customer, id);
  }
}
