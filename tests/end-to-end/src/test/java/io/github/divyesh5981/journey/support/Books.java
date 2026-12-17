package io.github.divyesh5981.journey.support;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.jayway.jsonpath.JsonPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.web.client.RestClient;

/** What each part of the shop believes about the orders for some products. */
public final class Books {

  private static final int PAGE = 1000;

  private final String ourOrders;
  private final String ourProducts;

  public Books(List<UUID> products) {
    ourProducts = products.stream().map(id -> "'" + id + "'").collect(joining(","));
    ourOrders = "(SELECT order_id FROM order_item WHERE product_id IN (" + ourProducts + "))";
  }

  /** The state of each order, such as CONFIRMED or CANCELLED OUT_OF_STOCK. */
  public Map<UUID, String> orders() throws Exception {
    return LocalSystem.query(
            "orders",
            "SELECT id, concat_ws(' ', status, cancel_reason) FROM orders WHERE id IN " + ourOrders)
        .stream()
        .collect(toMap(row -> UUID.fromString(row[0]), row -> row[1]));
  }

  public Map<UUID, Integer> sold() throws Exception {
    return quantities(
        "orders",
        "SELECT product_id, sum(quantity) FROM order_item JOIN orders ON orders.id = order_id"
            + " WHERE status = 'CONFIRMED' AND product_id IN ("
            + ourProducts
            + ")"
            + " GROUP BY product_id");
  }

  public Map<UUID, Integer> reserved() throws Exception {
    return quantities(
        "inventory",
        "SELECT product_id, reserved FROM stock WHERE product_id IN (" + ourProducts + ")");
  }

  public List<Payment> paymentsFor(Set<UUID> orders) throws Exception {
    return LocalSystem.query(
            "payments",
            "SELECT id, order_id, status, (amount * 100)::bigint, attempts FROM payment")
        .stream()
        .map(row ->
            new Payment(
                UUID.fromString(row[0]),
                UUID.fromString(row[1]),
                row[2],
                Long.parseLong(row[3]),
                Integer.parseInt(row[4])))
        .filter(payment -> orders.contains(payment.order()))
        .toList();
  }

  /** The provider's own list, in the order of the requests. One charge may be asked for twice. */
  public List<Charge> successfulCharges() {
    String journal =
        RestClient.create(Settings.PROVIDER)
            .get()
            .uri("/__admin/requests")
            .retrieve()
            .body(String.class);
    List<Map<String, Object>> requests =
        JsonPath.read(journal, "$.requests[?(@.response.status == 201)].request");
    return requests.stream().map(Books::charge).toList();
  }

  /** Money that the provider took without any payment of ours, for example for a second time. */
  public List<Charge> unexplained(List<Charge> charges) throws Exception {
    Set<UUID> ourPayments =
        LocalSystem.query("payments", "SELECT id FROM payment WHERE status = 'SUCCEEDED'").stream()
            .map(row -> UUID.fromString(row[0]))
            .collect(toSet());
    return charges.stream().filter(charge -> !ourPayments.contains(charge.payment())).toList();
  }

  /** The subjects of all emails that name an order. */
  public Map<UUID, List<String>> emailsAbout(Set<UUID> orders) {
    var client = RestClient.create(Settings.MAILBOX);
    var found = new HashMap<UUID, List<String>>();
    for (int start = 0; ; start += PAGE) {
      List<Message> page =
          client
              .get()
              .uri("/api/v1/messages?limit={limit}&start={start}", PAGE, start)
              .retrieve()
              .body(Page.class)
              .messages();
      if (page.isEmpty()) {
        return found;
      }
      for (Message message : page) {
        UUID order = message.order();
        if (orders.contains(order)) {
          found.merge(
              order,
              List.of(message.subject()),
              (one, other) -> Stream.of(one, other).flatMap(List::stream).toList());
        }
      }
    }
  }

  public static Set<UUID> ordersWith(Map<UUID, String> orders, String status) {
    return orders.entrySet().stream()
        .filter(order -> order.getValue().equals(status))
        .map(Map.Entry::getKey)
        .collect(toSet());
  }

  private static Map<UUID, Integer> quantities(String database, String sql) throws Exception {
    return LocalSystem.query(database, sql).stream()
        .collect(toMap(row -> UUID.fromString(row[0]), row -> Integer.parseInt(row[1])));
  }

  private static Charge charge(Map<String, Object> request) {
    Map<String, String> headers = JsonPath.read(request, "$.headers");
    String key =
        headers.entrySet().stream()
            .filter(header -> header.getKey().equalsIgnoreCase("Idempotency-Key"))
            .findFirst()
            .orElseThrow()
            .getValue();
    Number amount = JsonPath.read((String) request.get("body"), "$.amount");
    return new Charge(UUID.fromString(key), amount.longValue());
  }

  public record Payment(UUID id, UUID order, String status, long cents, int attempts) {}

  public record Charge(UUID payment, long cents) {}

  private record Page(List<Message> messages) {}

  private record Message(
      @JsonProperty("Subject") String subject, @JsonProperty("Snippet") String beginning) {

    UUID order() {
      String number = beginning.replaceFirst("(?s).*Order number: (\\S+).*", "$1");
      try {
        return UUID.fromString(number);
      } catch (IllegalArgumentException _) {
        return null;
      }
    }
  }
}
