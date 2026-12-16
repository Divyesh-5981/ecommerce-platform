package io.github.divyesh5981.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import io.github.divyesh5981.notification.NotificationTopics;
import io.github.divyesh5981.notification.support.IntegrationTest;
import io.github.divyesh5981.notification.support.Mailbox;
import io.github.divyesh5981.notification.support.Mailbox.Email;
import io.github.divyesh5981.support.test.KafkaProbe;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.client.RestTestClient;

@IntegrationTest
class OrderEmailsIT {

  private static final int MORE_THAN_WE_RETRY_OTHER_FAILURES = 6;

  @Autowired private KafkaProbe kafka;
  @Autowired private Mailbox mailbox;
  @Autowired private RestTestClient client;
  @MockitoSpyBean private JavaMailSender mail;

  private final UUID order = UUID.randomUUID();
  private final String alice = "alice." + order + "@example.com";

  @Test
  void tellsTheCustomerWhatTheyBought() {
    send(
        "OrderConfirmed",
        """
        {"orderId": "%s", "customerId": "a", "contactEmail": "%s",
         "items": [{"name": "Café lamp", "quantity": 2, "total": {"amount": 39.98, "currency": "USD"}},
                   {"name": "Chair", "quantity": 1, "total": {"amount": 80.50, "currency": "USD"}}],
         "total": {"amount": 120.48, "currency": "USD"}}
        """);

    Email email = mailbox.waitForEmailTo(alice);

    assertThat(email.subject()).isEqualTo("Your order is confirmed");
    assertThat(email.text())
        .contains("2 x Café lamp: 39.98 USD", "1 x Chair: 80.50 USD", "Total: 120.48 USD")
        .contains(order.toString());
  }

  @ParameterizedTest
  @CsvSource({
    "OUT_OF_STOCK,     out of stock",
    "PAYMENT_REFUSED,  Your cart is still there",
    "SOMETHING_NEW,    We had to cancel your order"
  })
  void saysWhyAnOrderIsCancelled(String reason, String words) {
    cancel(UUID.randomUUID(), reason);

    Email email = mailbox.waitForEmailTo(alice);

    assertThat(email.subject()).isEqualTo("Your order is cancelled");
    assertThat(email.text()).contains(words);
  }

  @Test
  void sendsOneEmailWhenTheMessageArrivesTwice() {
    UUID message = UUID.randomUUID();
    cancel(message, "OUT_OF_STOCK");
    cancel(message, "OUT_OF_STOCK");
    send("OrderCancelled", "{broken");

    kafka.waitFor(NotificationTopics.ORDER_EVENTS + "-dlt", order, 1);
    assertThat(mailbox.emailsTo(alice)).hasSize(1);
  }

  @Test
  void setsAnEmailAsideThatTheServerRefuses() {
    mailbox.refuseEveryAddress(true);
    try {
      cancel(UUID.randomUUID(), "OUT_OF_STOCK");

      kafka.waitFor(NotificationTopics.ORDER_EVENTS + "-dlt", order, 1);
    } finally {
      mailbox.refuseEveryAddress(false);
    }
    assertThat(mailbox.emailsTo(alice)).isEmpty();
  }

  @Test
  void waitsWithoutGivingUpWhileTheMailServerDoesNotAnswer() {
    mailbox.stopAnswering();
    try {
      cancel(UUID.randomUUID(), "OUT_OF_STOCK");
      verify(mail, timeout(20_000).atLeast(MORE_THAN_WE_RETRY_OTHER_FAILURES))
          .send(any(SimpleMailMessage.class));
    } finally {
      mailbox.answerAgain();
    }

    assertThat(mailbox.waitForEmailTo(alice).subject()).isEqualTo("Your order is cancelled");
  }

  @Test
  void hasNoPublicEndpoints() {
    client.get().uri("/api/v1/notifications").exchange().expectStatus().isUnauthorized();
  }

  private void cancel(UUID message, String reason) {
    kafka.send(
        NotificationTopics.ORDER_EVENTS,
        order,
        message,
        "OrderCancelled",
        "{\"orderId\": \"%s\", \"contactEmail\": \"%s\", \"reason\": \"%s\"}"
            .formatted(order, alice, reason));
  }

  private void send(String type, String body) {
    kafka.send(
        NotificationTopics.ORDER_EVENTS,
        order,
        UUID.randomUUID(),
        type,
        body.contains("%s") ? body.formatted(order, alice) : body);
  }
}
