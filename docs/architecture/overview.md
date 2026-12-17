# System overview

## The services

```mermaid
flowchart TD
    Client[Browser or API client]
    Keycloak[Keycloak<br/>login and tokens]
    Gateway[API Gateway]

    Client -->|1. log in| Keycloak
    Client -->|2. request with token| Gateway

    Gateway --> Catalog
    Gateway --> Cart
    Gateway --> Order
    Gateway -->|admins only| Inventory

    Cart -->|REST: does this product exist?| Catalog
    Order -->|REST: what is in the cart?| Cart
    Order -->|REST: what is the real price?| Catalog

    Order <-->|events| Kafka{{Kafka}}
    Inventory <-->|events| Kafka
    Payment <-->|events| Kafka
    Kafka -->|events| Notification
    Kafka -->|events| Cart
    Payment -->|REST: charge the card| Provider[Payment provider]
    Notification -->|SMTP| Mail[Mail server]

    Catalog --- CatalogDb[(Postgres)]
    Cart --- CartStore[(Redis)]
    Gateway --- LimitStore[(Redis)]
    Order --- OrderDb[(Postgres)]
    Inventory --- InventoryDb[(Postgres)]
    Payment --- PaymentDb[(Postgres)]
    Notification --- NotificationDb[(Postgres)]
```

## Who owns what

| Service | Owns | Does not own |
|---|---|---|
| Catalog | Products, categories, current price | Stock levels |
| Cart | What a customer plans to buy | Prices. It stores product ids and quantities only |
| Order | Orders, the price at time of purchase, delivery address, order status | Payment details |
| Inventory | Stock on hand and reservations | Product names or prices |
| Payment | Payment attempts and results | Order status |
| Notification | Which messages were sent | Customer accounts |

Keycloak owns users, passwords and roles. The gateway owns no data.

## Two rules

1. **A service never reads another service's database.** It asks over REST or listens for events. Otherwise one team's table change breaks another team's service.
2. **REST when we need the answer now. Events when something has happened and others may care.**

## Database layout

Locally, one Postgres server holds one database and one login per service. A service cannot log in to another service's database, so the boundary is real, and we do not pay for five servers. A larger company would often use separate servers so that one busy service cannot slow down the rest.
