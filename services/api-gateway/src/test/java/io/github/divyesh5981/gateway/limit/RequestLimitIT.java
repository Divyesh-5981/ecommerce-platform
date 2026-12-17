package io.github.divyesh5981.gateway.limit;

import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.RedisServer;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

/** Customers get tokens back so slowly that a slow machine cannot change a result. */
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {
      "limits.storefront-key=the-key",
      "limits.customer.burst=5",
      "limits.customer.per-minute=2",
      "limits.orders.burst=2",
      "limits.orders.per-minute=1",
      "limits.address.burst=20",
      "limits.address.per-minute=600"
    })
@AutoConfigureRestTestClient
@Import({FakeKeycloak.Setup.class, RedisServer.class})
class RequestLimitIT {

  private static final String PRODUCTS = "/api/v1/products";
  private static final String ORDERS = "/api/v1/orders";
  private static final int CUSTOMER_BURST = 5;

  private static final WireMockServer SERVICES = start();

  @Autowired private RestTestClient client;
  @Autowired private MeterRegistry metrics;
  @Autowired private StringRedisTemplate redis;

  private String alice;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    properties.add("CATALOG_URL", SERVICES::baseUrl);
    properties.add("ORDER_URL", SERVICES::baseUrl);
  }

  @AfterAll
  static void stop() {
    SERVICES.stop();
  }

  @BeforeEach
  void meetANewCustomer() {
    alice = newCustomer();
  }

  @Test
  void refusesACustomerWhoSendsTooMuchAndSaysWhenToComeBack() {
    double before = refused("customer");
    useUp(alice, CUSTOMER_BURST);

    call(HttpMethod.GET, PRODUCTS, alice)
        .expectStatus()
        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
        .expectHeader()
        .value("Retry-After", seconds -> assertThat(Integer.parseInt(seconds)).isBetween(1, 30))
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TOO_MANY_REQUESTS")
        .jsonPath("$.detail")
        .value(text -> assertThat(text).asString().matches("Too many requests. Try again in .*"));
    assertThat(refused("customer")).isEqualTo(before + 1);
    assertThat(requestsThatArrivedFrom(alice)).isEqualTo(CUSTOMER_BURST);
  }

  @Test
  void doesNotLetOneCustomerDisturbAnother() {
    useUp(alice, CUSTOMER_BURST);
    expect(HttpStatus.TOO_MANY_REQUESTS, HttpMethod.GET, PRODUCTS, alice);

    expect(HttpStatus.OK, HttpMethod.GET, PRODUCTS, newCustomer());
  }

  @Test
  void neverGivesTheSameTokenToTwoRequestsAtTheSameMoment() throws Exception {
    int requests = 40;
    var start = new CyclicBarrier(requests);
    Callable<HttpStatus> request =
        () -> {
          start.await();
          return HttpStatus.valueOf(
              call(HttpMethod.GET, PRODUCTS, alice).returnResult(Void.class).getStatus().value());
        };

    try (var threads = Executors.newFixedThreadPool(requests)) {
      assertThat(
              threads.invokeAll(Stream.generate(() -> request).limit(requests).toList()).stream()
                  .map(Future::resultNow))
          .filteredOn(HttpStatus.OK::equals)
          .hasSize(CUSTOMER_BURST);
    }
  }

  @Test
  void limitsNewOrdersMoreStrictlyThanEverythingElse() {
    expect(HttpStatus.OK, HttpMethod.POST, ORDERS, alice);
    expect(HttpStatus.OK, HttpMethod.POST, ORDERS, alice);

    expect(HttpStatus.TOO_MANY_REQUESTS, HttpMethod.POST, ORDERS, alice);

    expect(HttpStatus.OK, HttpMethod.GET, ORDERS, alice);
  }

  @Test
  void fillsTheBucketAgain() {
    useUpTheBucketOfThisAddress();

    await().untilAsserted(() -> expect(HttpStatus.OK, HttpMethod.GET, PRODUCTS, null));
  }

  @Test
  void doesNotBelieveAStrangerWhoClaimsToHaveAnotherAddress() {
    useUpTheBucketOfThisAddress();

    boolean refusedOnce =
        IntStream.range(0, 100)
            .anyMatch(i ->
                client
                    .get()
                    .uri(PRODUCTS)
                    .header("X-Forwarded-For", "203.0.113." + i)
                    .header("Forwarded", "for=203.0.113." + i)
                    .exchange()
                    .returnResult(Void.class)
                    .getStatus()
                    .isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS));
    assertThat(refusedOnce).isTrue();
  }

  @Test
  void givesEveryGuestOfTheStorefrontTheirOwnBucket() {
    useUpTheBucketOf("203.0.113.1");

    expect(HttpStatus.OK, askFor("203.0.113.2", "the-key"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "a-guess"})
  void doesNotBelieveAnAddressWithoutTheRightKey(String key) {
    useUpTheBucketOfThisAddress();

    boolean refusedOnce =
        IntStream.range(0, 100)
            .anyMatch(i ->
                askFor("203.0.114." + i, key)
                    .returnResult(Void.class)
                    .getStatus()
                    .isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS));
    assertThat(refusedOnce).isTrue();
  }

  @Test
  void answersEvenIfTheStorefrontSendsNonsense() {
    useUpTheBucketOf("203.0.113.4");

    assertThat(askFor("unknown", "the-key").returnResult(Void.class).getStatus())
        .isIn(HttpStatus.OK, HttpStatus.TOO_MANY_REQUESTS);
  }

  @Test
  void keepsTheKeyAndTheAddressAwayFromTheServices() {
    expect(HttpStatus.OK, askFor("203.0.113.3", "the-key"));

    SERVICES.verify(0, anyRequestedFor(anyUrl()).withHeader(CallerAddress.KEY, matching(".*")));
    SERVICES.verify(
        0, anyRequestedFor(anyUrl()).withHeader(CallerAddress.CUSTOMER_ADDRESS, matching(".*")));
  }

  @Test
  void doesNotLetAFalseTokenUseUpTheRequestsOfACustomer() {
    String victim = UUID.randomUUID().toString();
    for (int i = 0; i < CUSTOMER_BURST + 1; i++) {
      expect(HttpStatus.UNAUTHORIZED, HttpMethod.GET, PRODUCTS, FakeKeycloak.forgedToken(victim));
    }

    expect(HttpStatus.OK, HttpMethod.GET, PRODUCTS, FakeKeycloak.tokenWithoutRoles(victim));
  }

  @Test
  void forgetsACallerWhoseBucketIsFullAgain() {
    expect(HttpStatus.OK, HttpMethod.GET, PRODUCTS, alice);
    expect(HttpStatus.OK, HttpMethod.POST, ORDERS, alice);

    assertThat(redis.keys("limit:*"))
        .isNotEmpty()
        .allSatisfy(bucket -> assertThat(redis.getExpire(bucket)).isBetween(0L, 600L));
  }

  private void useUp(String token, int requests) {
    for (int i = 0; i < requests; i++) {
      expect(HttpStatus.OK, HttpMethod.GET, PRODUCTS, token);
    }
  }

  private void useUpTheBucketOfThisAddress() {
    await()
        .pollInSameThread()
        .pollInterval(Duration.ofMillis(1))
        .untilAsserted(() -> expect(HttpStatus.TOO_MANY_REQUESTS, HttpMethod.GET, PRODUCTS, null));
  }

  private void useUpTheBucketOf(String guest) {
    await()
        .pollInSameThread()
        .pollInterval(Duration.ofMillis(1))
        .untilAsserted(() -> expect(HttpStatus.TOO_MANY_REQUESTS, askFor(guest, "the-key")));
  }

  private ResponseSpec askFor(String guest, String key) {
    return client
        .get()
        .uri(PRODUCTS)
        .header(CallerAddress.CUSTOMER_ADDRESS, guest)
        .header(CallerAddress.KEY, key)
        .exchange();
  }

  private void expect(HttpStatus status, HttpMethod method, String path, String token) {
    expect(status, call(method, path, token));
  }

  private static void expect(HttpStatus status, ResponseSpec answer) {
    answer.expectStatus().isEqualTo(status);
  }

  private ResponseSpec call(HttpMethod method, String path, String token) {
    return client
        .method(method)
        .uri(path)
        .headers(headers -> {
          if (token != null) {
            headers.setBearerAuth(token);
          }
        })
        .exchange();
  }

  private double refused(String limit) {
    return metrics.get("requests.refused").tag("limit", limit).counter().count();
  }

  private static int requestsThatArrivedFrom(String token) {
    return SERVICES
        .findAll(anyRequestedFor(anyUrl()).withHeader("Authorization", equalTo("Bearer " + token)))
        .size();
  }

  private static String newCustomer() {
    return FakeKeycloak.tokenWithoutRoles(UUID.randomUUID().toString());
  }

  private static WireMockServer start() {
    var server = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
    server.start();
    server.stubFor(any(anyUrl()).willReturn(ok()));
    return server;
  }
}
