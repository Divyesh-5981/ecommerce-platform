package io.github.divyesh5981.notification.email;

import java.util.Objects;
import java.util.UUID;

/** The reason is plain text, so a new one in Order gets a general email instead of none. */
record OrderCancelled(UUID orderId, String contactEmail, String reason) {

  OrderCancelled {
    Objects.requireNonNull(orderId, "orderId");
    Objects.requireNonNull(contactEmail, "contactEmail");
    Objects.requireNonNull(reason, "reason");
  }
}
