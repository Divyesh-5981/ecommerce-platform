package io.github.divyesh5981.cart.cart;

import static io.github.divyesh5981.cart.support.FakeCatalog.product;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import io.github.divyesh5981.cart.catalog.CatalogUnavailableException;
import io.github.divyesh5981.cart.support.FakeCatalog;
import io.github.divyesh5981.cart.support.IntegrationTest;
import io.github.divyesh5981.support.security.CustomerId;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.client.HttpClientErrorException;

@IntegrationTest
class CatalogTroubleIT {

  private static final UUID LAMP = new UUID(0, 1);
  private static final UUID CHAIR = new UUID(0, 2);
  private static final String LAMP_JSON = product(LAMP, "Lamp", "19.99", "USD");

  @Autowired private CartService carts;
  @Autowired private FakeCatalog catalog;
  @Autowired private CircuitBreakerRegistry circuitBreakers;

  private final CustomerId customer = new CustomerId(UUID.randomUUID().toString());

  @BeforeEach
  void startWithALampInTheCart() {
    circuitBreakers.circuitBreaker("catalog").reset();
    catalog.sells(LAMP_JSON);
    carts.setQuantity(customer, LAMP, 1);
  }

  @Test
  void hidesAShortFailureByTryingOnceMore() {
    catalog.failsOnceAndThenSells(LAMP_JSON);

    assertThat(carts.view(customer).pricesAvailable()).isTrue();
    assertThat(catalog.requestCount()).isEqualTo(2);
  }

  @Test
  void showsTheCartWithoutPricesWhenCatalogIsDown() {
    catalog.answersWith(500);

    CartResponse cart = carts.view(customer);

    assertThat(cart.pricesAvailable()).isFalse();
    assertThat(cart.items())
        .singleElement()
        .satisfies(item -> {
          assertThat(item.productId()).isEqualTo(LAMP);
          assertThat(item.availability()).isEqualTo(CartResponse.Availability.UNKNOWN);
        });
  }

  @Test
  void doesNotWaitForASlowCatalog() {
    catalog.answersAfter(Duration.ofSeconds(5));
    Instant start = Instant.now();

    assertThat(carts.view(customer).pricesAvailable()).isFalse();
    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofMillis(2_500));
  }

  @Test
  void doesNotWaitForAnAnswerThatArrivesDropByDrop() {
    catalog.answersDropByDrop(LAMP_JSON);
    Instant start = Instant.now();

    assertThat(carts.view(customer).pricesAvailable()).isFalse();
    assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofMillis(2_500));
  }

  @Test
  void showsTheCartWithoutPricesWhenTheAnswerIsUnreadable() {
    catalog.answersWithSomethingUnreadable();

    assertThat(carts.view(customer).pricesAvailable()).isFalse();
  }

  @Test
  void showsTheCartWithoutPricesWhenTheConnectionBreaksHalfway() {
    catalog.breaksTheConnectionHalfway();

    assertThat(carts.view(customer).pricesAvailable()).isFalse();
  }

  @Test
  void refusesANewProductButStillChangesAKnownOneWhenCatalogIsDown() {
    catalog.answersWith(503);

    assertThatThrownBy(() -> carts.setQuantity(customer, CHAIR, 1))
        .isInstanceOf(CatalogUnavailableException.class);
    carts.setQuantity(customer, LAMP, 4);
    assertThat(carts.view(customer).items()).extracting("quantity").containsExactly(4);
  }

  @Test
  void stopsCallingACatalogThatKeepsFailingAndComesBackWhenItRecovers() {
    catalog.answersWith(500);
    for (int i = 0; i < 10; i++) {
      carts.view(customer);
    }
    int callsUntilOpen = catalog.requestCount();

    carts.view(customer);
    assertThat(catalog.requestCount())
        .as("no call while the circuit is open")
        .isEqualTo(callsUntilOpen);

    catalog.sells(LAMP_JSON);
    await().atMost(Duration.ofSeconds(5)).until(() -> carts.view(customer).pricesAvailable());
  }

  @Test
  void doesNotRetryOrHideARequestThatIsOurOwnMistake() {
    catalog.answersWith(400);

    assertThatThrownBy(() -> carts.view(customer)).isInstanceOf(HttpClientErrorException.class);
    assertThat(catalog.requestCount()).isEqualTo(1);
  }
}
