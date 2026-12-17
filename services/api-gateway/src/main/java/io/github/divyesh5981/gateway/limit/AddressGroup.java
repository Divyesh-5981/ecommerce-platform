package io.github.divyesh5981.gateway.limit;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HexFormat;

/** The addresses that belong to one caller. */
final class AddressGroup {

  private static final int HOME_NETWORK_BYTES = 8;

  private AddressGroup() {}

  /**
   * With IPv6, a home gets 64 bits of addresses for itself. If each address counted alone, one
   * computer could take a new one for every request.
   */
  static String of(String address) {
    InetAddress parsed = InetAddress.ofLiteral(address);
    if (parsed instanceof Inet6Address) {
      byte[] network = Arrays.copyOf(parsed.getAddress(), HOME_NETWORK_BYTES);
      return HexFormat.of().formatHex(network) + "/64";
    }
    return parsed.getHostAddress();
  }
}
