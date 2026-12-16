package io.github.divyesh5981.support.messaging;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("messaging")
record MessagingProperties(Duration sendInterval, Duration retryDelay) {}
