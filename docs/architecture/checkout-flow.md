# Checkout flow

The details are in [Order and Inventory](order-and-inventory.md) and [Payment and Notification](payment-and-notification.md).

A **saga** is a chain of small steps where each step has an undo. We need it because one database transaction cannot cover several services.

## When everything works

```mermaid
sequenceDiagram
    actor Customer
    participant Order
    participant Kafka
    participant Inventory
    participant Payment
    participant Notification
    participant Cart

    Customer->>Order: Place order
    Order->>Order: Save as PENDING
    Order-->>Customer: 202 Accepted with order id
    Order->>Kafka: Reserve stock
    Kafka->>Inventory: Reserve stock
    Inventory->>Kafka: Stock reserved
    Kafka->>Order: Stock reserved
    Order->>Kafka: Take payment
    Kafka->>Payment: Take payment
    Payment->>Kafka: Payment succeeded
    Kafka->>Order: Payment succeeded
    Order->>Order: Mark CONFIRMED
    Order->>Kafka: Order confirmed
    Kafka->>Notification: Order confirmed
    Kafka->>Cart: Order confirmed
    Notification->>Customer: Email
    Cart->>Cart: Take out what was bought
```

## When payment fails

```mermaid
sequenceDiagram
    participant Order
    participant Kafka
    participant Inventory
    participant Payment

    Note over Order,Payment: Stock is already reserved
    Payment->>Kafka: Payment refused
    Kafka->>Order: Payment refused
    Order->>Order: Mark CANCELLING
    Order->>Kafka: Release stock
    Kafka->>Inventory: Release stock
    Inventory->>Kafka: Stock released
    Kafka->>Order: Stock released
    Order->>Order: Mark CANCELLED
    Order->>Kafka: Order cancelled, for the email
```

The undo goes through the same outbox and inbox as everything else. If Inventory is down, the order stays `CANCELLING` until it is back.

## Order status

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> STOCK_RESERVED: stock reserved
    PENDING --> CANCELLED: not enough stock
    STOCK_RESERVED --> CONFIRMED: payment succeeded
    STOCK_RESERVED --> CANCELLING: payment refused
    CANCELLING --> CANCELLED: stock released
    CONFIRMED --> [*]
    CANCELLED --> [*]
```
