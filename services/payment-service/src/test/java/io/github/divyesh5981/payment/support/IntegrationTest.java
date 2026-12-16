package io.github.divyesh5981.payment.support;

import io.github.divyesh5981.support.test.FakeKeycloak;
import io.github.divyesh5981.support.test.KafkaContainers;
import io.github.divyesh5981.support.test.PostgresContainer;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/**
 * The whole service on a random port, with a real Postgres and Kafka. Only the provider is fake.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = {
      "messaging.retry-delay=10ms",
      "service-calls.retry-delay=10ms",
      "service-calls.circuit-open-for=100ms",
      "spring.http.serviceclient.payment-provider.read-timeout=300ms",
      "payments.provider-key=test-key",
      "payments.first-pause=50ms",
      "payments.longest-pause=200ms"
    })
@AutoConfigureRestTestClient
@Import({
  PostgresContainer.class,
  KafkaContainers.class,
  FakeProvider.Setup.class,
  FakeKeycloak.Setup.class
})
public @interface IntegrationTest {}
