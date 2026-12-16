package io.github.divyesh5981.notification.support;

import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

/** The same mailbox that Compose runs. It can refuse every address, or stop answering. */
public class Mailbox {

  private static final int SMTP = 1025;
  private static final int WEB = 8025;

  private final GenericContainer<?> container =
      new GenericContainer<>("axllent/mailpit:v1.35.1")
          .withExposedPorts(SMTP, WEB)
          .withEnv("MP_ENABLE_CHAOS", "true")
          .waitingFor(Wait.forHttp("/readyz").forPort(WEB));

  public record Email(@JsonProperty("Subject") String subject, @JsonProperty("Text") String text) {}

  private record Found(List<Summary> messages) {}

  private record Summary(@JsonProperty("ID") String id) {}

  public List<Email> emailsTo(String address) {
    return web()
        .get()
        .uri("/api/v1/search?query={query}", "to:\"" + address + "\"")
        .retrieve()
        .body(Found.class)
        .messages()
        .stream()
        .map(found ->
            web().get().uri("/api/v1/message/{id}", found.id()).retrieve().body(Email.class))
        .toList();
  }

  public Email waitForEmailTo(String address) {
    return await().until(() -> emailsTo(address), emails -> !emails.isEmpty()).getFirst();
  }

  public void refuseEveryAddress(boolean refuse) {
    web()
        .put()
        .uri("/api/v1/chaos")
        .contentType(MediaType.APPLICATION_JSON)
        .body(Map.of("Recipient", Map.of("ErrorCode", 550, "Probability", refuse ? 100 : 0)))
        .retrieve()
        .toBodilessEntity();
  }

  public void stopAnswering() {
    container.getDockerClient().pauseContainerCmd(container.getContainerId()).exec();
  }

  public void answerAgain() {
    container.getDockerClient().unpauseContainerCmd(container.getContainerId()).exec();
  }

  private RestClient web() {
    return RestClient.create("http://" + container.getHost() + ":" + container.getMappedPort(WEB));
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Setup {

    @Bean(destroyMethod = "stop")
    Mailbox mailbox() {
      Mailbox mailbox = new Mailbox();
      mailbox.container.start();
      return mailbox;
    }

    @Bean
    DynamicPropertyRegistrar mailAddress(Mailbox mailbox) {
      return properties -> {
        properties.add("MAIL_HOST", mailbox.container::getHost);
        properties.add("MAIL_PORT", () -> mailbox.container.getMappedPort(SMTP));
      };
    }
  }

  void stop() {
    container.stop();
  }
}
