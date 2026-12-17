package io.github.divyesh5981.order.contract;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.LambdaDsl;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import io.github.divyesh5981.order.cart.CartItem;
import io.github.divyesh5981.order.cart.CustomerCart;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** What Order needs from Cart. */
@IntegrationTest
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "cart-service")
class CartConsumerContractIT {

  private static final UUID LAMP = new UUID(0, 1);

  @Autowired private FakeShop shop;
  @Autowired private CustomerCart cart;

  @BeforeEach
  void logIn() {
    Jwt token = Jwt.withTokenValue("a-token").header("alg", "RS256").subject("alice").build();
    SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token));
  }

  @AfterEach
  void logOut() {
    SecurityContextHolder.clearContext();
  }

  @Pact(consumer = "order-service", provider = "cart-service")
  V4Pact itemsInTheCart(PactDslWithProvider cart) {
    return cart.given("the customer has a product in the cart")
        .uponReceiving("a question for the items of this customer")
        .method("GET")
        .path("/api/v1/cart/items")
        .matchHeader("Authorization", "Bearer .+", "Bearer a-token")
        .willRespondWith()
        .status(200)
        .body(
            LambdaDsl.newJsonArrayMinLike(
                    1,
                    items ->
                        items.object(
                            item -> item.uuid("productId", LAMP).integerType("quantity", 2)))
                .build())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "itemsInTheCart")
  void readsWhatTheCustomerWantsToBuy(MockServer mockCart) {
    shop.forwardTo(mockCart.getUrl());

    assertThat(cart.items()).containsExactly(new CartItem(LAMP, 2));
  }
}
