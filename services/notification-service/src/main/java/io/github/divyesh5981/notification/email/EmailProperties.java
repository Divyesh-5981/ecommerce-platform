package io.github.divyesh5981.notification.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("emails")
record EmailProperties(String from) {}
