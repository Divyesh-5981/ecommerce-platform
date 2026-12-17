package io.github.divyesh5981.gateway.limit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AddressGroupTest {

  @Test
  void countsEachIpv4AddressAlone() {
    assertThat(AddressGroup.of("203.0.113.7")).isNotEqualTo(AddressGroup.of("203.0.113.8"));
  }

  @Test
  void countsAllIpv6AddressesOfOneHomeTogether() {
    assertThat(AddressGroup.of("2001:db8:1:2::1"))
        .isEqualTo(AddressGroup.of("2001:db8:1:2:ffff:ffff:ffff:ffff"))
        .isNotEqualTo(AddressGroup.of("2001:db8:1:3::1"));
  }

  @Test
  void readsAnIpv4AddressWrittenAsIpv6() {
    assertThat(AddressGroup.of("::ffff:203.0.113.7")).isEqualTo(AddressGroup.of("203.0.113.7"));
  }
}
