package io.github.divyesh5981.journey.support;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Does what a browser does: opens the login page, sends the form, and swaps the code for a token.
 */
final class LoginPage {

  private static final String OPENID = Settings.LOGIN + "/protocol/openid-connect";
  private static final String CLIENT = "storefront";
  private static final String BACK_TO = "http://localhost:3000/";
  private static final Pattern FORM = Pattern.compile("<form[^>]+action=\"([^\"]+)\"");
  private static final Pattern CODE = Pattern.compile("[?&]code=([^&]+)");
  private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();

  private final HttpClient browser =
      HttpClient.newBuilder().cookieHandler(new BrowserCookies()).build();

  String tokenFor(String user) {
    String secret = newSecret();
    String form = find(FORM, openPage(secret)).replace("&amp;", "&");
    String code = sendPassword(form, user);
    return swapForToken(code, secret);
  }

  private String openPage(String secret) {
    String question =
        encode(
            Map.of(
                "client_id",
                CLIENT,
                "response_type",
                "code",
                "scope",
                "openid",
                "redirect_uri",
                BACK_TO,
                "code_challenge",
                sha256(secret),
                "code_challenge_method",
                "S256"));
    HttpResponse<String> page = send(HttpRequest.newBuilder(at(OPENID + "/auth?" + question)));
    assertThat(page.statusCode()).as("the login page").isEqualTo(200);
    return page.body();
  }

  private String sendPassword(String form, String user) {
    HttpResponse<String> answer =
        post(form, Map.of("username", user, "password", Settings.password()));
    assertThat(answer.statusCode()).as("the login of %s", user).isEqualTo(302);
    return find(CODE, answer.headers().firstValue("Location").orElseThrow());
  }

  private String swapForToken(String code, String secret) {
    HttpResponse<String> answer =
        post(
            OPENID + "/token",
            Map.of(
                "grant_type", "authorization_code",
                "client_id", CLIENT,
                "client_secret", Settings.secret("STOREFRONT_LOGIN_SECRET"),
                "redirect_uri", BACK_TO,
                "code", code,
                "code_verifier", secret));
    assertThat(answer.statusCode()).as("the code for a token").isEqualTo(200);
    return JsonPath.read(answer.body(), "$.access_token");
  }

  private HttpResponse<String> post(String address, Map<String, String> fields) {
    return send(
        HttpRequest.newBuilder(at(address))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(BodyPublishers.ofString(encode(fields))));
  }

  private HttpResponse<String> send(HttpRequest.Builder request) {
    try {
      return browser.send(request.build(), BodyHandlers.ofString());
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(exception);
    }
  }

  private static String find(Pattern pattern, String text) {
    Matcher matcher = pattern.matcher(text);
    assertThat(matcher.find()).as("%s in %s", pattern, text).isTrue();
    return matcher.group(1);
  }

  private static String encode(Map<String, String> fields) {
    return fields.entrySet().stream()
        .map(field -> field.getKey() + "=" + URLEncoder.encode(field.getValue(), UTF_8))
        .collect(Collectors.joining("&"));
  }

  private static URI at(String address) {
    return URI.create(address);
  }

  private static String newSecret() {
    byte[] random = new byte[32];
    new SecureRandom().nextBytes(random);
    return BASE64.encodeToString(random);
  }

  private static String sha256(String text) {
    try {
      return BASE64.encodeToString(
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(UTF_8)));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }

  /** These cookies are only for encrypted connections. Browsers make an exception for localhost. */
  private static final class BrowserCookies extends CookieManager {

    @Override
    public void put(URI address, Map<String, List<String>> headers) throws IOException {
      super.put(address, headers);
      getCookieStore().getCookies().forEach(cookie -> cookie.setSecure(false));
    }
  }
}
