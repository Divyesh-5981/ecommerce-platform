# Payment and Notification

The whole journey of an order is in [Checkout flow](checkout-flow.md). This page covers the parts that are new after stock is reserved.

## Payment comes last

Reserving stock is easy to undo. Taking money is not: a refund takes days and the customer sees both lines on the bank statement. So we take the money only when nothing else can fail. After a successful payment the order is always confirmed, and we never need a refund to repair our own flow.

## Card details never reach us

The browser sends the card to the payment provider and gets a short reference back, such as `pm_card_visa`. The customer sends us only this reference as `paymentMethod`. A company that touches card numbers must follow the strict PCI DSS rules, so we stay away from them.

## A payment without an answer is not a failed payment

We ask the provider to charge 49 dollars, and the connection breaks. Did it take the money? We cannot know.

| Wrong way | What can happen |
|---|---|
| Treat it as failed and cancel the order | The customer paid and gets nothing |
| Send the request again | The customer pays twice |
| Send it again with the same `Idempotency-Key` | The provider recognises it and gives the first answer again |

The key is the id of our payment row, which is saved before the first try.

| Answer of the provider | What we do |
|---|---|
| 201 | Paid |
| 402 refused, 422 unknown payment method | Refused. The order is cancelled |
| Everything else: 5xx, 401, 429, a timeout, no connection | We know nothing. Try again later with the same key |

Only a clear "no" counts as no.

### The key does not live forever

Stripe forgets a key after 24 hours. The same request would then be a new charge. So 20 hours after the first try we stop, mark the payment `NEEDS_REVIEW` and log an error. A person looks at the provider's records and decides. Stock stays reserved until then.

Source: [Stripe, Idempotent requests](https://docs.stripe.com/api/idempotent_requests), checked on 16 December 2026.

## How one payment runs

```mermaid
sequenceDiagram
    participant Kafka
    participant Listener
    participant Table as Table payment
    participant Job
    participant Provider

    Kafka->>Listener: TakePayment
    Listener->>Table: Save as PENDING
    Job->>Table: Claim it for 30 seconds
    Job->>Provider: Charge, with the payment id as key
    Provider-->>Job: 201
    Job->>Table: One transaction: SUCCEEDED, and the answer in the outbox
```

- **Why not charge inside the listener?** One strange payment would hold up all payments behind it. And the database connection would stay busy while we wait for the provider.
- **Claiming** means: set `next_attempt_at` to 30 seconds from now and commit. Another copy of the service then skips this payment. If our copy crashes, the claim simply runs out and someone else continues.
- **`SELECT ... FOR UPDATE SKIP LOCKED`** lets two copies claim at the same time without waiting for each other.
- The pause between tries doubles from 1 second to 1 minute.

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> PENDING: no clear answer
    PENDING --> SUCCEEDED: paid
    PENDING --> REFUSED: refused
    PENDING --> NEEDS_REVIEW: no clear answer for 20 hours
    SUCCEEDED --> [*]
    REFUSED --> [*]
    NEEDS_REVIEW --> [*]
```

## Topics

| Topic | Messages | Written by | Read by |
|---|---|---|---|
| `inventory.commands` | `ReserveStock`, `ReleaseStock` | Order | Inventory |
| `inventory.events` | `StockReserved`, `StockRejected`, `StockReleased` | Inventory | Order |
| `payment.commands` | `TakePayment` | Order | Payment |
| `payment.events` | `PaymentSucceeded`, `PaymentRefused` | Payment | Order |
| `order.events` | `OrderConfirmed`, `OrderCancelled` | Order | Cart, Notification |

The first four are a conversation: Order asks and waits. `order.events` is an announcement. Order does not know who listens, so a new listener needs no change in Order.

## Cart after the purchase

Cart takes the bought quantities out when the order is confirmed. If the payment fails, the cart is still full and the customer can try again.

It does not empty the whole cart, because the customer may have added something in the meantime.

Subtracting twice would be wrong, and Cart has no database for an inbox. So one Lua script does both in Redis: it remembers the order id for 14 days and subtracts. Redis runs a script without interruption, so both happen or none.

**Known limit:** a customer orders two lamps, empties the cart and adds two lamps again, all before the first order is decided. The late message then takes out the new lamps. Nobody pays a wrong amount, because an order checks the total first. Many shops avoid this by locking the cart during checkout.

## Emails

Notification sends one email when an order is confirmed or cancelled. The address comes from the customer's token when the order is placed, and travels in the event.

A mail server cannot recognise a repeat. If we crash after sending and before saving, the customer gets the same email twice. The other way round, the email could be lost. Twice is better than never.

| Failure | What we do |
|---|---|
| Mail server down | Wait and try again, without limit |
| Mail server refuses this one address | Three more tries, then the dead letter topic |

## Local stand-ins

| Real world | On our machine |
|---|---|
| A provider such as Stripe | WireMock with fixed answers. `pm_card_visa` works, `pm_card_visa_chargeDeclined` is refused |
| A mail server | Mailpit. It shows every email at http://localhost:8025 and sends none |

## New endpoints and codes

Payment and Notification have no public endpoints. `POST /api/v1/orders` has one new required field, `paymentMethod`. Since phase 11, it also takes a `deliveryAddress`. It is optional, so that older callers still work, and no other service gets it.

| Code | Status | Meaning |
|---|---|---|
| `EMAIL_NOT_VERIFIED` | 409 | The account has no verified email address, so we could not tell the customer how it went |
