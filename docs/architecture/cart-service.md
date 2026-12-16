# Cart service

## Who it talks to

```mermaid
flowchart LR
    Client --> Cart[Cart service]
    Cart --> CartRedis[(Redis for carts<br/>saved to disk, never drops data)]
    Cart -->|names and prices| Catalog[Catalog service]
    Catalog --> CacheRedis[(Redis for caching<br/>memory only, drops old entries)]
    Catalog --> Db[(Postgres)]
```

The two Redis servers have opposite jobs. A cache may forget anything at any time. A cart may not. One server cannot be set up for both.

## What is stored

One Redis hash per customer: `cart:{customerId}`, holding `productId -> quantity`. Nothing else.

No prices are stored. A price in a cart from last week would be wrong, so we ask Catalog each time.

| Limit | Value | Why |
|---|---|---|
| Different products | 50 | One lookup to Catalog stays small |
| Quantity per product | 1 to 99 | Stops typing mistakes and abuse |
| Life without changes | 30 days | Old carts clean themselves up |

When an order is confirmed, the bought quantities are taken out. See [Payment and Notification](payment-and-notification.md#cart-after-the-purchase).

## Endpoints

| Method | Path | Result |
|---|---|---|
| GET | `/api/v1/cart` | Items with current names and prices, and totals per currency |
| GET | `/api/v1/cart/items` | Only product ids and quantities. Does not ask Catalog. Order uses it |
| PUT | `/api/v1/cart/items/{productId}` | Sets the quantity. 204 |
| DELETE | `/api/v1/cart/items/{productId}` | Removes the item. 204, even if it was not there |
| DELETE | `/api/v1/cart` | Empties the cart. 204 |

The quantity is **set**, not added. If the network drops the answer and the client sends "3" again, the cart still holds 3. With "add 3" it would hold 6.

## When Catalog is slow or down

```mermaid
flowchart TD
    Call[Need product details] --> Breaker{Circuit breaker<br/>open?}
    Breaker -->|yes| Fail[Give up at once]
    Breaker -->|no| Try[Call Catalog<br/>wait at most 800 ms]
    Try -->|answer| Done[Use it]
    Try -->|timeout, 5xx or broken answer,<br/>first time| Wait[Wait about 100 ms] --> Breaker
    Try -->|failed again| Fail
```

| Action | Catalog down | Why |
|---|---|---|
| View the cart | Works, but without names and prices. `pricesAvailable` is `false` | Seeing your items beats an error page |
| Change or remove an item you have | Works | We already checked that product |
| Add a new product | 503 | We cannot know that the product exists |

| Code | Status | Meaning |
|---|---|---|
| `PRODUCT_NOT_FOUND` | 404 | The product does not exist or is not for sale |
| `CART_FULL` | 409 | The cart already holds 50 different products |
| `CATALOG_UNAVAILABLE` | 503 | We could not check a new product |
| `TEMPORARILY_UNAVAILABLE` | 503 | The Redis that stores carts is down or too slow |

Errors use the [shared format](catalog-service.md#error-format).

The customer is the `sub` of the login token. No header or parameter can change it. See [login and gateway](login-and-gateway.md).
