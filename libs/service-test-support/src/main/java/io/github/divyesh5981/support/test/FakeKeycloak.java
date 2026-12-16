package io.github.divyesh5981.support.test;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

/** Publishes a real public key and signs real tokens, so every check on a token really runs. */
public final class FakeKeycloak implements AutoCloseable {

  private static final String ISSUER = "http://keycloak.test/realms/shop";
  private static final RSAKey KEY = newKey();

  private final HttpServer server;

  FakeKeycloak() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    byte[] keys = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
    server.createContext(
        "/certs",
        exchange -> {
          exchange.sendResponseHeaders(200, keys.length);
          try (var body = exchange.getResponseBody()) {
            body.write(keys);
          }
        });
    server.start();
  }

  public static String tokenFor(String subject, String... roles) {
    return sign(KEY, claims(subject).claim("realm_access", Map.of("roles", List.of(roles))));
  }

  /** Keycloak leaves the claim out when a user has no role at all. */
  public static String tokenWithoutRoles(String subject) {
    return sign(KEY, claims(subject));
  }

  public static String tokenWithEmail(String subject, String email, boolean verified) {
    return sign(KEY, claims(subject).claim("email", email).claim("email_verified", verified));
  }

  public static String expiredToken(String subject) {
    return sign(KEY, claims(subject).expirationTime(Date.from(Instant.now().minusSeconds(3_600))));
  }

  public static String tokenForAnotherApi(String subject) {
    return sign(KEY, claims(subject).audience("some-other-api"));
  }

  public static String tokenFromAnotherIssuer(String subject) {
    return sign(KEY, claims(subject).issuer("http://evil.test/realms/shop"));
  }

  public static String forgedToken(String subject, String... roles) {
    return sign(newKey(), claims(subject).claim("realm_access", Map.of("roles", List.of(roles))));
  }

  @Override
  public void close() {
    server.stop(0);
  }

  private static JWTClaimsSet.Builder claims(String subject) {
    return new JWTClaimsSet.Builder()
        .issuer(ISSUER)
        .audience("shop-api")
        .subject(subject)
        .expirationTime(Date.from(Instant.now().plusSeconds(300)));
  }

  private static String sign(RSAKey key, JWTClaimsSet.Builder claims) {
    try {
      var header = new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build();
      var token = new SignedJWT(header, claims.build());
      token.sign(new RSASSASigner(key));
      return token.serialize();
    } catch (JOSEException exception) {
      throw new IllegalStateException("Could not sign a test token", exception);
    }
  }

  private static RSAKey newKey() {
    try {
      return new RSAKeyGenerator(2048).keyID("test-key").generate();
    } catch (JOSEException exception) {
      throw new IllegalStateException("Could not create a test key", exception);
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  public static class Setup {

    @Bean
    FakeKeycloak fakeKeycloak() throws IOException {
      return new FakeKeycloak();
    }

    /** Fills the same two variables as Compose does, so the shared settings file is tested too. */
    @Bean
    DynamicPropertyRegistrar tokenSettings(FakeKeycloak keycloak) {
      return properties -> {
        properties.add("TOKEN_ISSUER", () -> ISSUER);
        properties.add(
            "TOKEN_KEYS_URL",
            () -> "http://127.0.0.1:" + keycloak.server.getAddress().getPort() + "/certs");
      };
    }
  }
}
