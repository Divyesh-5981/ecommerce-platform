package io.github.divyesh5981.journey;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import io.github.divyesh5981.journey.support.Customer;
import io.github.divyesh5981.journey.support.Customer.CartItem;
import io.github.divyesh5981.journey.support.Customer.Order;
import io.github.divyesh5981.journey.support.Inbox;
import io.github.divyesh5981.journey.support.Inbox.Address;
import io.github.divyesh5981.journey.support.Inbox.Email;
import io.github.divyesh5981.journey.support.LocalSystem;
import io.github.divyesh5981.journey.support.ShopOwner;
import io.github.divyesh5981.journey.support.ShopOwner.Stock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

/** What customers of the whole running shop go through. */
class OrderJourney {

  private final ShopOwner owner = new ShopOwner();
  private final Customer alice = Customer.logIn("alice");
  private final Inbox inbox = new Inbox();

  @Test
  void aCustomerBuysALamp() {
    UUID lamp = owner.sells("Reading lamp", "24.50", 3);
    alice.putsIntoCart(lamp, 2);

    Order order = alice.orders("49.00", Customer.GOOD_CARD);

    alice.waitsFor(order, "CONFIRMED");
    alice.waitsForCart(List.of());
    assertThat(owner.looksAtStockOf(lamp)).isEqualTo(new Stock(2, 1));
    Email email = inbox.waitForEmailAbout(order);
    assertThat(email.to()).containsExactly(new Address(alice.email()));
    assertThat(email.subject()).isEqualTo("Your order is confirmed");
    assertThat(email.text()).contains("2 x Reading lamp: 49.00 USD");
  }

  @Test
  void aRefusedCardGivesTheStockBackAndKeepsTheCart() {
    UUID lamp = owner.sells("Desk lamp", "10.00", 3);
    alice.putsIntoCart(lamp, 2);

    Order order = alice.orders("20.00", Customer.REFUSED_CARD);

    assertThat(alice.waitsFor(order, "CANCELLED").cancelReason()).isEqualTo("PAYMENT_REFUSED");
    assertThat(owner.looksAtStockOf(lamp)).isEqualTo(new Stock(0, 3));
    assertThat(inbox.waitForEmailAbout(order).text()).contains("You were not charged");
    assertThat(alice.cart()).containsExactly(new CartItem(lamp, 2));
  }

  @Test
  void onlyOneOfTwoCustomersGetsTheLastItem() {
    UUID lamp = owner.sells("The last lamp", "10.00", 1);
    Customer bob = Customer.logIn("bob");
    alice.putsIntoCart(lamp, 1);
    bob.putsIntoCart(lamp, 1);

    var ofAlice = CompletableFuture.supplyAsync(() -> alice.orders("10.00", Customer.GOOD_CARD));
    Order ofBob = bob.orders("10.00", Customer.GOOD_CARD);

    assertThat(List.of(alice.waitsForTheEndOf(ofAlice.join()), bob.waitsForTheEndOf(ofBob)))
        .extracting(Order::status, Order::cancelReason)
        .containsExactlyInAnyOrder(tuple("CONFIRMED", null), tuple("CANCELLED", "OUT_OF_STOCK"));
    assertThat(owner.looksAtStockOf(lamp)).isEqualTo(new Stock(1, 0));
  }

  @Test
  void anOrderWaitsWhilePaymentIsDownAndThenFinishes() throws Exception {
    UUID lamp = owner.sells("A patient lamp", "10.00", 1);
    alice.putsIntoCart(lamp, 1);
    Order order;
    LocalSystem.stop("payment-service");
    try {
      order = alice.orders("10.00", Customer.GOOD_CARD);
      alice.waitsFor(order, "STOCK_RESERVED");
    } finally {
      LocalSystem.start("payment-service");
    }

    alice.waitsFor(order, "CONFIRMED");
  }
}
