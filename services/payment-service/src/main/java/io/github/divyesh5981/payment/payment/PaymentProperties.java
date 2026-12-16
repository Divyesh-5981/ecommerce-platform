package io.github.divyesh5981.payment.payment;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param claimFor must be longer than one try can take, or two copies work on the same payment
 * @param repeatSafelyFor must be shorter than the provider remembers an idempotency key
 */
@ConfigurationProperties("payments")
record PaymentProperties(
    int atTheSameTime,
    Duration claimFor,
    Duration firstPause,
    Duration longestPause,
    Duration repeatSafelyFor) {}
