package io.github.divyesh5981.notification.email;

import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Component;

@Component
class OrderEmails {

  private final MailSender mail;
  private final EmailProperties settings;

  OrderEmails(MailSender mail, EmailProperties settings) {
    this.mail = mail;
    this.settings = settings;
  }

  void confirmed(OrderConfirmed order) {
    String items =
        order.items().stream()
            .map(item -> item.quantity() + " x " + item.name() + ": " + item.total())
            .collect(Collectors.joining("\n"));
    String text =
        """
        Thank you for your order.

        %s

        Total: %s
        """
            .formatted(items, order.total());
    send(order.contactEmail(), "Your order is confirmed", text, order.orderId());
  }

  void cancelled(OrderCancelled order) {
    String text =
        switch (order.reason()) {
          case "OUT_OF_STOCK" ->
              """
              We are sorry. Something in your order is out of stock, so we had to cancel it.
              You were not charged.
              """;
          case "PAYMENT_REFUSED" ->
              """
              Your payment was refused, so we cancelled your order. You were not charged.
              Your cart is still there if you want to try again.
              """;
          default ->
              """
              We are sorry. We had to cancel your order.
              """;
        };
    send(order.contactEmail(), "Your order is cancelled", text, order.orderId());
  }

  private void send(String to, String subject, String text, UUID orderId) {
    var message = new SimpleMailMessage();
    message.setFrom(settings.from());
    message.setTo(to);
    message.setSubject(subject);
    message.setText(text + "\nOrder number: " + orderId + "\n");
    mail.send(message);
  }
}
