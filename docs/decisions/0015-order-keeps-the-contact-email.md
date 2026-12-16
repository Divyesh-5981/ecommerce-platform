# 0015. Order keeps the contact email

**Status:** Accepted, 16 December 2026

**Chosen:** Order reads the email address from the customer's token, stores it with the order and sends it in its events.

**Also considered:** Notification asks Keycloak for the address, or the app sends an address with the order.

**Why:** Notification needs no access to all customer accounts, and it works while Keycloak is down. An address in the request could be anyone's, so we could be used to send emails to strangers.

**What it costs us:** personal data is stored in one more table, and stays in Kafka for seven days. A request to delete a customer must cover both. An address that changes after the order is not noticed.
