package io.github.divyesh5981.order.order;

import static io.github.divyesh5981.order.support.Customer.newKey;
import static io.github.divyesh5981.order.support.FakeShop.item;
import static io.github.divyesh5981.order.support.FakeShop.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.divyesh5981.order.OrderTopics;
import io.github.divyesh5981.order.support.Customer;
import io.github.divyesh5981.order.support.FakeShop;
import io.github.divyesh5981.order.support.IntegrationTest;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class DeliveryAddressIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final String HOME =
      """
      {"recipient": "Alice Example", "line1": "12 Lake Road", "city": "Pune",
       "postalCode": "411001", "country": "IN"}
      """;

  @Autowired private RestTestClient client;
  @Autowired private FakeShop shop;
  @Autowired private KafkaProbe kafka;
  @Autowired private JdbcClient jdbc;

  private Customer alice;

  @BeforeEach
  void putALampInTheCart() {
    shop.reset();
    alice = Customer.of(client);
    shop.cartOf(alice.token(), item(LAMP, 1));
    shop.catalogSells(product(LAMP, "Lamp", "10.00", "USD"));
  }

  @Test
  void keepsTheAddressWithTheOrder() {
    OrderResponse order = placed(HOME, newKey());

    alice
        .look(order.id())
        .expectBody()
        .json("{\"deliveryAddress\": " + HOME + "}")
        .jsonPath("$.deliveryAddress.line2")
        .isEqualTo(null);
  }

  @Test
  void stillAcceptsAnOrderWithoutAnAddress() {
    assertThat(placed("null", newKey()).deliveryAddress()).isNull();
  }

  @Test
  void doesNotTellOtherServicesWhereTheCustomerLives() {
    UUID order = placed(HOME, newKey()).id();

    assertThat(kafka.waitFor(OrderTopics.INVENTORY_COMMANDS, order, 1).getFirst().value())
        .doesNotContain("Lake Road");
  }

  @Test
  void refusesToSendARepeatedOrderSomewhereElse() {
    String key = newKey();
    OrderResponse first = placed(HOME, key);

    assertThat(placed(HOME, key).id()).isEqualTo(first.id());
    alice
        .orderTo(HOME.replace("12 Lake", "99 Lake"), key, "10.00")
        .expectStatus()
        .isEqualTo(409)
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("IDEMPOTENCY_KEY_REUSED");
  }

  @ParameterizedTest
  @CsvSource({"Alice Example, ' ', recipient", "12 Lake Road, '', line1", "IN, India, country"})
  void namesThePartOfTheAddressThatIsWrong(String good, String bad, String field) {
    alice
        .orderTo(HOME.replace("\"" + good + "\"", "\"" + bad + "\""), newKey(), "10.00")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.errors[0].field")
        .isEqualTo("deliveryAddress." + field);
  }

  @Test
  void theDatabaseRefusesHalfAnAddressEvenIfTheApplicationAllowsIt() {
    UUID order = placed(HOME, newKey()).id();

    assertThatThrownBy(() ->
            jdbc.sql("UPDATE orders SET delivery_city = NULL WHERE id = ?").param(order).update())
        .isInstanceOf(DataIntegrityViolationException.class)
        .hasMessageContaining("ck_orders_delivery_complete");
  }

  private OrderResponse placed(String address, String key) {
    return alice
        .orderTo(address, key, "10.00")
        .expectStatus()
        .isAccepted()
        .expectBody(OrderResponse.class)
        .returnResult()
        .getResponseBody();
  }
}
