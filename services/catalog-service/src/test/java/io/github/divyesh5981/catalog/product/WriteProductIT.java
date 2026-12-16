package io.github.divyesh5981.catalog.product;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.divyesh5981.catalog.support.IntegrationTest;
import io.github.divyesh5981.support.test.FakeKeycloak;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

@IntegrationTest
class WriteProductIT {

  private static final String ADMIN = FakeKeycloak.tokenFor("adam", "admin");

  private static final String PRODUCTS = "/api/v1/products";

  @Autowired private RestTestClient client;

  @Test
  void createsAProductThatCanBeReadBack() {
    var created =
        create(product("WRITE-NEW", "12.50"))
            .expectStatus()
            .isCreated()
            .returnResult(ProductResponse.class);
    ProductResponse body = created.getResponseBody();

    assertThat(created.getResponseHeaders().getLocation()).hasToString(PRODUCTS + "/" + body.id());
    assertThat(read(body.id())).isEqualTo(body);
  }

  @Test
  void refusesASkuThatIsTaken() {
    create(product("WRITE-TAKEN", "5")).expectStatus().isCreated();

    expectConflict(create(product("WRITE-TAKEN", "5")), "DUPLICATE_SKU");
  }

  @Test
  void letsOnlyOneOfTwoSimultaneousCreatesWin() throws Exception {
    assertThat(statusesOfTwoAtOnce(() -> create(product("WRITE-RACE", "5"))))
        .containsExactlyInAnyOrder(201, 409);
  }

  @Test
  void updatesAProduct() {
    ProductResponse before = created("WRITE-UPDATE");

    update(before.id(), before.version(), "30.00")
        .expectStatus()
        .isOk()
        .expectBody()
        .jsonPath("$.price.amount")
        .isEqualTo(30.00)
        .jsonPath("$.version")
        .isEqualTo(before.version() + 1);
  }

  @Test
  void doesNotLetAnOldPageOverwriteANewPrice() {
    ProductResponse bothAdminsSee = created("WRITE-STALE");
    update(bothAdminsSee.id(), bothAdminsSee.version(), "99.00").expectStatus().isOk();

    expectConflict(
        update(bothAdminsSee.id(), bothAdminsSee.version(), "12.50"), "CONCURRENT_UPDATE");
    assertThat(read(bothAdminsSee.id()).price().amount()).isEqualByComparingTo("99.00");
  }

  @Test
  void letsOnlyOneOfTwoSimultaneousUpdatesWin() throws Exception {
    ProductResponse product = created("WRITE-UPDATE-RACE");

    assertThat(statusesOfTwoAtOnce(() -> update(product.id(), product.version(), "77.00")))
        .containsExactlyInAnyOrder(200, 409);
  }

  @Test
  void archivesAProductAndAcceptsTheSameRequestTwice() {
    UUID id = created("WRITE-ARCHIVE").id();

    archive(id).expectStatus().isNoContent();
    archive(id).expectStatus().isNoContent();
    client.get().uri(PRODUCTS + "/" + id).exchange().expectStatus().isNotFound();
    update(id, 1, "5").expectStatus().isNotFound();
  }

  @Test
  void cannotArchiveAProductThatNeverExisted() {
    archive(UUID.randomUUID()).expectStatus().isNotFound();
  }

  @ParameterizedTest
  @CsvSource({
    "lower-case, Lamp, 5, USD, sku",
    "WRITE-BAD, ' ', 5, USD, name",
    "WRITE-BAD, 'Nul \\u0000', 5, USD, name",
    "WRITE-BAD, Lamp, 0, USD, price.amount",
    "WRITE-BAD, Lamp, -1, USD, price.amount",
    "WRITE-BAD, Lamp, 19.999, USD, price.amount",
    "WRITE-BAD, Lamp, 10.5, JPY, price.amount",
    "WRITE-BAD, Lamp, 5, ZZZ, price.currency",
    "WRITE-BAD, Lamp, 5, XAU, price.currency"
  })
  void namesTheFieldThatIsWrong(
      String sku, String name, String amount, String currency, String field) {
    create(product(sku, name, amount, currency, "home"))
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("VALIDATION_FAILED")
        .jsonPath("$.errors[0].field")
        .isEqualTo(field);
  }

  @Test
  void refusesAnUnknownCategory() {
    create(product("WRITE-BAD", "Car", "5", "USD", "cars"))
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("UNKNOWN_CATEGORY");
  }

  @Test
  void refusesABodyThatIsNotJson() {
    create("{not json")
        .expectStatus()
        .isBadRequest()
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("BAD_REQUEST");
  }

  private List<Integer> statusesOfTwoAtOnce(Callable<ResponseSpec> request) throws Exception {
    CyclicBarrier start = new CyclicBarrier(2);
    Callable<Integer> together =
        () -> {
          start.await();
          return request.call().returnResult(String.class).getStatus().value();
        };
    try (var executor = Executors.newFixedThreadPool(2)) {
      Future<Integer> first = executor.submit(together);
      Future<Integer> second = executor.submit(together);
      return List.of(first.get(), second.get());
    }
  }

  private static void expectConflict(ResponseSpec response, String code) {
    response.expectStatus().isEqualTo(409).expectBody().jsonPath("$.code").isEqualTo(code);
  }

  private ProductResponse created(String sku) {
    return create(product(sku, "12.50")).returnResult(ProductResponse.class).getResponseBody();
  }

  private ProductResponse read(UUID id) {
    return client
        .get()
        .uri(PRODUCTS + "/" + id)
        .exchange()
        .returnResult(ProductResponse.class)
        .getResponseBody();
  }

  private ResponseSpec create(String json) {
    return client
        .post()
        .uri(PRODUCTS)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .body(json)
        .exchange();
  }

  private ResponseSpec update(UUID id, long version, String amount) {
    String json =
        """
        {"version": %d, "name": "Desk lamp", "description": "Warm light",
         "price": {"amount": %s, "currency": "USD"}, "category": "home"}
        """
            .formatted(version, amount);
    return client
        .put()
        .uri(PRODUCTS + "/" + id)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .contentType(MediaType.APPLICATION_JSON)
        .body(json)
        .exchange();
  }

  private ResponseSpec archive(UUID id) {
    return client
        .delete()
        .uri(PRODUCTS + "/" + id)
        .headers(headers -> headers.setBearerAuth(ADMIN))
        .exchange();
  }

  private static String product(String sku, String amount) {
    return product(sku, "Desk lamp", amount, "USD", "home");
  }

  private static String product(
      String sku, String name, String amount, String currency, String category) {
    return """
    {"sku": "%s", "name": "%s", "description": "Warm light",
     "price": {"amount": %s, "currency": "%s"}, "category": "%s"}
    """
        .formatted(sku, name, amount, currency, category);
  }
}
