# Checkout flow

The first half, up to reserved stock, is settled in [Order and Inventory](order-and-inventory.md). The payment half is a draft until Phase 5.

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
    Notification->>Customer: Email
```

## When payment fails

```mermaid
sequenceDiagram
    participant Order
    participant Kafka
    participant Inventory
    participant Payment

    Note over Order,Payment: Stock is already reserved
    Payment->>Kafka: Payment failed
    Kafka->>Order: Payment failed
    Order->>Kafka: Release stock
    Kafka->>Inventory: Release stock
    Inventory->>Kafka: Stock released
    Kafka->>Order: Stock released
    Order->>Order: Mark CANCELLED
```

## Order status

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> STOCK_RESERVED: stock reserved
    PENDING --> CANCELLED: not enough stock
    STOCK_RESERVED --> CONFIRMED: payment succeeded
    STOCK_RESERVED --> CANCELLING: payment failed
    CANCELLING --> CANCELLED: stock released
    CONFIRMED --> [*]
    CANCELLED --> [*]
```
