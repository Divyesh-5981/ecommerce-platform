package io.github.divyesh5981.gateway.limit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param customer for everything a logged-in customer does
 * @param orders a second limit, only for placing orders
 * @param address for everyone without a login
 */
@Validated
@ConfigurationProperties("limits")
record LimitProperties(
    @Valid @NotNull Limit customer, @Valid @NotNull Limit orders, @Valid @NotNull Limit address) {

  /**
   * @param burst how many requests may come at once
   * @param perMinute how many may come in the long run
   */
  record Limit(@Positive int burst, @Positive int perMinute) {

    double millisPerRequest() {
      return 60_000.0 / perMinute;
    }
  }
}
