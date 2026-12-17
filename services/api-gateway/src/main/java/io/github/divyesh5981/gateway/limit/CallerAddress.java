package io.github.divyesh5981.gateway.limit;

import static java.nio.charset.StandardCharsets.UTF_8;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.filter.HttpHeadersFilter.RequestHttpHeadersFilter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.ServerRequest;

/**
 * Finds out from which address a request really comes. All guests of the storefront arrive from its
 * server, so it tells us the address of each guest. Anyone could send us such a header, so we only
 * believe it together with a key.
 */
@Component
class CallerAddress implements RequestHttpHeadersFilter {

  static final String KEY = "X-Storefront-Key";
  static final String CUSTOMER_ADDRESS = "X-Customer-Address";

  private final byte[] key;

  /** Without a key in the settings, nobody is believed. */
  CallerAddress(@Value("${limits.storefront-key}") String key) {
    this.key = key.getBytes(UTF_8);
  }

  String of(HttpServletRequest request) {
    String customer = request.getHeader(CUSTOMER_ADDRESS);
    return customer != null && comesFromTheStorefront(request) && isAddress(customer)
        ? customer
        : request.getRemoteAddr();
  }

  /** The services need neither of the two. */
  @Override
  public HttpHeaders apply(HttpHeaders headers, ServerRequest request) {
    var forService = new HttpHeaders();
    forService.putAll(headers);
    forService.remove(KEY);
    forService.remove(CUSTOMER_ADDRESS);
    return forService;
  }

  private static boolean isAddress(String text) {
    try {
      InetAddress.ofLiteral(text);
      return true;
    } catch (IllegalArgumentException _) {
      return false;
    }
  }

  private boolean comesFromTheStorefront(HttpServletRequest request) {
    String sent = request.getHeader(KEY);
    // equals() stops at the first wrong letter, and that time would give the key away bit by bit.
    return key.length > 0 && sent != null && MessageDigest.isEqual(key, sent.getBytes(UTF_8));
  }
}
