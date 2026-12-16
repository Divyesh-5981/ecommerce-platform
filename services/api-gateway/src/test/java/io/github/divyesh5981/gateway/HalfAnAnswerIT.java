package io.github.divyesh5981.gateway;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.divyesh5981.support.test.FakeKeycloak;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;

/** A service that is killed can still have sent the start of its answer. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(FakeKeycloak.Setup.class)
class HalfAnAnswerIT {

  private static final ServerSocket DYING_SERVICE = open();

  @Autowired private RestTestClient client;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    properties.add("CATALOG_URL", () -> "http://127.0.0.1:" + DYING_SERVICE.getLocalPort());
  }

  @AfterAll
  static void stop() throws IOException {
    DYING_SERVICE.close();
  }

  @ParameterizedTest
  @ValueSource(strings = {"Content-Length: 500", "Transfer-Encoding: chunked"})
  void answers503WhenAServiceDiesAfterTheHeaders(String lengthHeader) {
    dieAfterSending(lengthHeader, "");

    client
        .get()
        .uri("/api/v1/products")
        .exchange()
        .expectStatus()
        .isEqualTo(503)
        .expectHeader()
        .valueEquals("X-Content-Type-Options", "nosniff")
        .expectBody()
        .jsonPath("$.code")
        .isEqualTo("TEMPORARILY_UNAVAILABLE");
  }

  @Test
  void breaksTheConnectionWhenTheClientAlreadyHasTheFirstPart() {
    String firstPart = "x".repeat(100_000);
    dieAfterSending(
        "Transfer-Encoding: chunked",
        Integer.toHexString(firstPart.length()) + "\r\n" + firstPart + "\r\n");

    assertThatThrownBy(
            () -> client.get().uri("/api/v1/products").exchange().returnResult(String.class))
        .hasMessageContaining("Failed to get response content");
  }

  private static void dieAfterSending(String lengthHeader, String body) {
    String headers = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" + lengthHeader;
    Thread.ofVirtual().start(() -> answerOnce(headers + "\r\n\r\n" + body));
  }

  private static void answerOnce(String answer) {
    try (Socket connection = DYING_SERVICE.accept()) {
      connection.getInputStream().read(new byte[8192]);
      connection.getOutputStream().write(answer.getBytes(US_ASCII));
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private static ServerSocket open() {
    try {
      return new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }
}
