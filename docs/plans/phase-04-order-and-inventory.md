# Phase 4: Order and Inventory

**Goal:** a customer places an order, and stock is reserved for it exactly once, even when messages repeat or a service crashes halfway.

**Design:** [order-and-inventory.md](../architecture/order-and-inventory.md)

| Step | What we add | What you learn |
|---|---|---|
| 4.1 | Kafka and two new databases in Compose | Topics, partitions, keys, consumer groups |
| 4.2 | Inventory: stock levels and reservations | Two buyers, one last item. Locks in a fixed order |
| 4.3 | One shared class for safe calls to another service | When a copied pattern should become a library |
| 4.4 | Order: create from the cart, safe to repeat | Idempotency keys, price changes, calling on behalf of a user |
| 4.5 | Outbox: save and publish without losing either | The dual write problem |
| 4.6 | Inbox, retries and a dead letter topic | Messages that repeat, and messages that can never work |
| 4.7 | Failure tests on the running system | Crashes, Kafka down, database down |

## Not in this phase

Payment, releasing stock again, emptying the cart and emails. They belong to the full saga in Phase 5. Until then a successful order ends as `STOCK_RESERVED`.
