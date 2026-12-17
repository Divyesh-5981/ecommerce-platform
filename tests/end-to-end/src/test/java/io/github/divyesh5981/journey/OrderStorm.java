package io.github.divyesh5981.journey;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.journey.support.Books;
import io.github.divyesh5981.journey.support.Books.Charge;
import io.github.divyesh5981.journey.support.Books.Payment;
import io.github.divyesh5981.journey.support.RestlessCustomer;
import io.github.divyesh5981.journey.support.ShopOwner;
import io.github.divyesh5981.journey.support.Troublemaker;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Customers order nonstop while everything below them is killed and frozen. Afterwards the orders,
 * the stock, the payments, the provider and the mailbox must tell the same story.
 *
 * <p>It takes several minutes and needs other settings, so only {@code scripts/storm.sh} runs it.
 */
class OrderStorm {

  private static final Logger LOG = LoggerFactory.getLogger(OrderStorm.class);
  private static final int CUSTOMERS = 24;
  private static final int PIECES_OF_THE_SCARCE_LAMP = 300;

  // A token lives for five minutes, so a storm must be shorter.
  private static final Duration LENGTH =
      Duration.ofSeconds(Integer.getInteger("storm.seconds", 120));

  private final ShopOwner owner = new ShopOwner();

  @Test
  void theBooksBalance() throws Exception {
    UUID scarce = owner.sells("A scarce lamp", "10.00", PIECES_OF_THE_SCARCE_LAMP);
    UUID common = owner.sells("A common lamp", "10.00", 1_000_000);
    var books = new Books(List.of(scarce, common));
    List<RestlessCustomer> customers = RestlessCustomer.open(CUSTOMERS);

    letThemShop(customers, scarce, common);
    Set<UUID> accepted =
        customers.stream().flatMap(customer -> customer.acceptedOrders().stream()).collect(toSet());
    LOG.info("{} orders accepted. Waiting until all are decided", accepted.size());
    Map<UUID, String> orders = onceAllAreDecided(books);
    LOG.info("{}", countsOf(orders));

    assertThat(orders.keySet()).as("every accepted order exists once").isEqualTo(accepted);
    assertThat(books.reserved())
        .as("the stock is held for confirmed orders, and for nothing else")
        .isEqualTo(books.sold());
    assertThat(books.reserved().get(scarce)).isLessThanOrEqualTo(PIECES_OF_THE_SCARCE_LAMP);
    theMoneyIsRight(books, orders);
    everyCustomerKnows(books, orders);
  }

  private static void letThemShop(List<RestlessCustomer> customers, UUID scarce, UUID common) {
    Instant end = Instant.now().plus(LENGTH);
    try (var threads = Executors.newFixedThreadPool(CUSTOMERS)) {
      var shopping =
          customers.stream()
              .map(customer -> threads.submit(() -> customer.shopUntil(end, scarce, common)))
              .toList();
      try (var _ = new Troublemaker()) {
        await()
            .atMost(LENGTH.plusMinutes(1))
            .until(() -> Instant.now().isAfter(end.minusSeconds(15)));
      }
      for (var customer : shopping) {
        assertThat(customer).succeedsWithin(Duration.ofMinutes(5));
      }
    }
  }

  private static Map<UUID, String> onceAllAreDecided(Books books) {
    return await()
        .atMost(Duration.ofMinutes(10))
        .pollInterval(Duration.ofSeconds(5))
        .until(
            books::orders,
            orders ->
                orders.values().stream()
                    .allMatch(
                        status -> status.equals("CONFIRMED") || status.startsWith("CANCELLED")));
  }

  private static void theMoneyIsRight(Books books, Map<UUID, String> orders) throws Exception {
    List<Payment> payments = books.paymentsFor(orders.keySet());
    assertThat(ordersOf(payments, "SUCCEEDED"))
        .as("who paid gets the order, and who gets the order paid")
        .isEqualTo(Books.ordersWith(orders, "CONFIRMED"));
    assertThat(ordersOf(payments, "REFUSED"))
        .isEqualTo(Books.ordersWith(orders, "CANCELLED PAYMENT_REFUSED"));

    Map<UUID, Long> paid =
        payments.stream()
            .filter(payment -> payment.status().equals("SUCCEEDED"))
            .collect(toMap(Payment::id, Payment::cents));
    List<Charge> allCharges = books.successfulCharges();
    assertThat(books.unexplained(allCharges)).as("nobody paid twice").isEmpty();
    List<Charge> charges =
        allCharges.stream().filter(charge -> paid.containsKey(charge.payment())).toList();
    assertThat(charges.stream().distinct().collect(toMap(Charge::payment, Charge::cents)))
        .as("the provider took the same amounts")
        .isEqualTo(paid);
    LOG.info(
        "{} payments needed more than one try. The provider was asked again for {} that it already"
            + " had",
        payments.stream().filter(payment -> payment.attempts() > 1).count(),
        charges.size() - paid.size());
  }

  private static void everyCustomerKnows(Books books, Map<UUID, String> orders) {
    var expected =
        orders.entrySet().stream()
            .collect(
                toMap(
                    Map.Entry::getKey,
                    order ->
                        order.getValue().equals("CONFIRMED")
                            ? "Your order is confirmed"
                            : "Your order is cancelled"));
    await()
        .atMost(Duration.ofMinutes(2))
        .pollInterval(Duration.ofSeconds(5))
        .until(() -> books.emailsAbout(orders.keySet()).keySet().equals(orders.keySet()));
    Map<UUID, List<String>> emails = books.emailsAbout(orders.keySet());
    assertThat(emails)
        .allSatisfy((order, subjects) -> assertThat(subjects).containsOnly(expected.get(order)));
    LOG.info(
        "{} emails were sent twice",
        emails.values().stream().filter(subjects -> subjects.size() > 1).count());
  }

  private static Set<UUID> ordersOf(List<Payment> payments, String status) {
    return payments.stream()
        .filter(payment -> payment.status().equals(status))
        .map(Payment::order)
        .collect(toSet());
  }

  private static Map<String, Long> countsOf(Map<UUID, String> orders) {
    return orders.values().stream().collect(groupingBy(Function.identity(), counting()));
  }
}
