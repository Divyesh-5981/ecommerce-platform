# Phase 5: Payment, the full saga and Notification

**Goal:** an order ends as paid or cancelled. Nobody pays twice, no stock stays reserved for a cancelled order, and the customer gets an email.

**Design:** [payment-and-notification.md](../architecture/payment-and-notification.md)

| Step | What we add | What you learn |
|---|---|---|
| 5.1 | A pretend payment provider, a mailbox and two databases in Compose | Testing against services we do not own |
| 5.2 | Inventory: give stock back | An undo step that is safe to repeat |
| 5.3 | Payment: charge once, even without an answer | Idempotency keys from the caller's side, claims that run out |
| 5.4 | Order: the full saga | States, undo in the right order, the point of no return |
| 5.5 | Cart: take out what was bought | An inbox without a database |
| 5.6 | Notification: one email per result | When a repeat cannot be avoided |
| 5.7 | Failure tests on the running system | Books that must balance: orders, payments, stock |

## Not in this phase

- Refunds, returns and shipping. Stock of a confirmed order stays reserved, because nothing has left the warehouse yet.
- Cancelling by the customer.
- A screen for payments that need a review. Phase 6 adds the alert.
