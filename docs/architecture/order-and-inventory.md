# Order and Inventory

## From cart to reserved stock

```mermaid
sequenceDiagram
    actor Customer
    participant Order
    participant Cart
    participant Catalog
    participant Kafka
    participant Inventory

    Customer->>Order: POST /orders with an Idempotency-Key
    Order->>Cart: Which products and how many? (with the customer's token)
    Order->>Catalog: What do these products cost now?
    Order->>Order: One transaction: save order PENDING and message in the outbox
    Order-->>Customer: 202 with the order id
    Order->>Kafka: ReserveStock
    Kafka->>Inventory: ReserveStock
    Inventory->>Inventory: One transaction: reserve all or nothing, save the answer in the outbox
    Inventory->>Kafka: StockReserved or StockRejected
    Kafka->>Order: The answer
    Order->>Order: STOCK_RESERVED or CANCELLED
```

Why 202 and not 201? The order exists, but it is not decided yet. The customer looks at `GET /orders/{id}` to see how it ends.

## Saving and publishing belong together

The wrong way: save the order, then send the message. If the service crashes in between, the order waits forever. The other way round, stock is reserved for an order that does not exist. This is called the **dual write problem**.

The right way is an **outbox**: the message is saved as a row in the same database transaction as the order. A small job reads the rows and sends them to Kafka. Think of putting a letter in your own out tray. The letter is safe, even if the postman comes later.

The job may crash after sending and before marking the row as sent. Then it sends the message again. So every message arrives **at least once**, and the receiver must cope with repeats.

## Repeated messages

Each message has an id. The receiver saves that id in the same transaction as its work. If the id is already there, it does nothing. This table is called an **inbox**.

## Topics

| Topic | Messages | Written by | Read by |
|---|---|---|---|
| `inventory.commands` | `ReserveStock` | Order | Inventory |
| `inventory.events` | `StockReserved`, `StockRejected` | Inventory | Order |

The topics for payments and emails are in [Payment and Notification](payment-and-notification.md#topics).

- The key is always the order id. Kafka keeps messages with the same key in order.
- The headers carry `message-id` and `message-type`. The body is JSON.
- Each service has its own classes for the messages. It ignores fields it does not know, so the sender can add some.

## When a message cannot be handled

| Failure | What we do | Why |
|---|---|---|
| Our database is down | Wait and try again, without limit | Every message would fail. Giving up would move all of them aside |
| The message cannot be read | Straight to `<name>-dlt` | It will not become readable |
| Anything else | Three more tries, then move it to the topic `<name>-dlt` | One broken message must not block all others |

A **dead letter topic** is the shelf for letters nobody can deliver. Someone must look at it, so the alert `MessageSetAside` sends an email.

## When Kafka is away

Both services start and work without it, so Kafka is not part of their readiness check. Messages wait in the outbox. Each service creates the topics before it starts to listen, and tries again every second until Kafka answers.

If a copy crashes, Kafka gives its work to another one after 15 seconds.

## Stock

| Column | Meaning |
|---|---|
| `on_hand` | What is in the warehouse |
| `reserved` | What is promised to orders |

Free to sell is `on_hand - reserved`. The database refuses `reserved > on_hand`, so even a bug cannot sell more than we have.

A reservation locks the stock rows, checks them all and takes all or nothing. Rows are always locked in the order of their product id. Otherwise two orders could each hold a row the other one needs, and both wait forever. That is a **deadlock**.

## Endpoints

| Method | Path | Who | Result |
|---|---|---|---|
| POST | `/api/v1/orders` | Customer | 202 with the order. Needs the header `Idempotency-Key` |
| GET | `/api/v1/orders` | Customer | Own orders, newest first |
| GET | `/api/v1/orders/{id}` | Customer | Own order. 404 for someone else's |
| GET | `/api/v1/stock/{productId}` | Admin | Stock of one product |
| PUT | `/api/v1/stock/{productId}` | Admin | Sets `on_hand` |
| GET | `/api/v1/availability?ids=` | Everyone | `IN_STOCK`, `LOW` (5 or fewer) or `OUT` for up to 50 products. Never the number, because competitors read it too |

Someone else's order is 404 and not 403, because 403 would confirm that the order exists.

| Code | Status | Meaning |
|---|---|---|
| `CART_EMPTY` | 409 | Nothing to order |
| `PRODUCT_NOT_FOR_SALE` | 409 | Something in the cart is gone |
| `PRICE_CHANGED` | 409 | The total is not the one the customer agreed to |
| `MIXED_CURRENCIES` | 409 | One order has one currency |
| `IDEMPOTENCY_KEY_REUSED` | 409 | The same key came with a different request |
| `STOCK_BELOW_RESERVED` | 409 | Orders already hold more than the new level |

## Placing an order twice

A customer clicks twice, or the network drops our answer and the app tries again. The app sends the same `Idempotency-Key` both times. A unique constraint on customer and key lets only one order in, and the second request gets the first order back.

The customer also sends the total they saw. If a price changed in the meantime, we refuse instead of charging a different amount.
