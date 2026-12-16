package io.github.divyesh5981.support.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.support.ProducerListener;

@ExtendWith(OutputCaptureExtension.class)
class FailedSendLogTest {

  private final ApplicationContextRunner service =
      new ApplicationContextRunner()
          .withBean(SimpleMeterRegistry.class)
          .withPropertyValues("messaging.retry-delay=1s")
          .withConfiguration(
              AutoConfigurations.of(
                  MessagingAutoConfiguration.class,
                  KafkaAutoConfiguration.class,
                  JacksonAutoConfiguration.class));

  @Test
  @SuppressWarnings("unchecked")
  void neverShowsWhatIsInTheMessage(CapturedOutput output) {
    var message = new ProducerRecord<>("order.events", "key", "alice@example.com");

    service.run(context ->
        context
            .getBean(ProducerListener.class)
            .onError(message, null, new IllegalStateException("Kafka is down")));

    assertThat(output).contains("order.events", "Kafka is down").doesNotContain("alice");
  }
}
