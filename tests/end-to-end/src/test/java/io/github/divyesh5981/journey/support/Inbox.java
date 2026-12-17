package io.github.divyesh5981.journey.support;

import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.List;
import org.springframework.web.client.RestClient;

/** The mail server of the local system. It keeps every email instead of sending it. */
public final class Inbox {

  private final RestClient client = RestClient.create(Settings.MAILBOX);

  public Email waitForEmailAbout(Customer.Order order) {
    String id =
        await("an email about order " + order.id())
            .atMost(Duration.ofSeconds(60))
            .until(() -> search(order), found -> !found.messages().isEmpty())
            .messages()
            .getFirst()
            .id();
    return client.get().uri("/api/v1/message/{id}", id).retrieve().body(Email.class);
  }

  private Found search(Customer.Order order) {
    return client
        .get()
        .uri("/api/v1/search?query={order}", order.id())
        .retrieve()
        .body(Found.class);
  }

  public record Email(
      @JsonProperty("To") List<Address> to,
      @JsonProperty("Subject") String subject,
      @JsonProperty("Text") String text) {}

  public record Address(@JsonProperty("Address") String address) {}

  private record Found(List<Message> messages) {}

  private record Message(@JsonProperty("ID") String id) {}
}
