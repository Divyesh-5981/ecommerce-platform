package io.github.divyesh5981.support.http;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("service-calls")
record ServiceCallProperties(
    @DefaultValue("100ms") Duration retryDelay, @DefaultValue("10s") Duration circuitOpenFor) {}
