# Catalog service

## Path of one request

```mermaid
flowchart LR
    Client --> Controller[ProductController<br/>HTTP in and out]
    Controller --> Service[ProductService<br/>rules and transactions]
    Service --> Repository[ProductRepository<br/>database access]
    Repository --> Db[(Postgres)]
    Service -->|one product, kept 60 s| Cache[(Redis cache)]
    Controller -.->|any error| Errors[Error handler<br/>one error format]
```

Code is grouped by feature (`product`, `category`), not by layer (`controllers`, `services`). Everything about a product sits together, and most classes can stay private to their package.

## Tables

```mermaid
erDiagram
    CATEGORY ||--o{ PRODUCT : contains
    CATEGORY {
        uuid id PK
        varchar slug UK
        varchar name
    }
    PRODUCT {
        uuid id PK
        varchar sku UK
        varchar name
        text description
        numeric price_amount
        char price_currency
        varchar status
        uuid category_id FK
        bigint version
        timestamptz created_at
        timestamptz updated_at
    }
```

| Choice | Why |
|---|---|
| `numeric` for money, and a `Money` type in Java | `double` cannot store 0.10 exactly, so totals drift. `Money` keeps amount and currency together, so nobody can add dollars to euros by accident |
| Time-ordered UUIDs | Safe to show in URLs, unique across services, and kinder to the index than random UUIDs |
| `status` instead of deleting rows | Old orders still point at old products |
| `version` column | If two admins edit the same product, the second save is refused instead of silently wiping the first |

## Endpoints

| Method | Path | Result |
|---|---|---|
| GET | `/api/v1/products?q=&category=&minPrice=&maxPrice=&sort=&page=&size=` | One page of active products. Every part of the question is optional |
| GET | `/api/v1/products/{id}` | One product, or 404. May be up to 60 seconds old |
| GET | `/api/v1/products/lookup?ids=` | 1 to 50 products in one call. Never cached. Leaves out products that are missing or archived |
| POST | `/api/v1/products` | 201 with the new product. 409 if the SKU exists |
| PUT | `/api/v1/products/{id}` | Updated product. The body carries the version that was read. 409 if someone else changed it first |
| DELETE | `/api/v1/products/{id}` | 204. Archives the product, does not remove the row |
| GET | `/api/v1/categories` | All categories |

Everyone may read. Changing products needs the role `admin`. See [login and gateway](login-and-gateway.md).

| Code | Status | Meaning |
|---|---|---|
| `VALIDATION_FAILED` | 400 | One or more fields are wrong. `errors` names them |
| `NOT_LOGGED_IN` | 401 | No token, or a token that is expired or not for us |
| `NOT_ALLOWED` | 403 | We know who you are, but you may not do this |
| `UNKNOWN_CATEGORY` | 400 | The category slug does not exist |
| `PRODUCT_NOT_FOUND` | 404 | Never existed, or is archived |
| `DUPLICATE_SKU` | 409 | Another product has this SKU, including archived ones |
| `CONCURRENT_UPDATE` | 409 | The product changed since it was read |
| `TEMPORARILY_UNAVAILABLE` | 503 | The database is down or too slow |
| `INTERNAL_ERROR` | 500 | A bug. Details are only in our logs |

## Error format

Every service returns errors in the RFC 9457 "problem details" format, which Spring supports directly.

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "code": "VALIDATION_FAILED",
  "errors": [{ "field": "price", "message": "must be greater than 0" }]
}
```

A missing `type` means `about:blank` in this standard, which is "see the status code".

`code` is our addition. Clients should react to a stable code, not to text that may be reworded.

## Search

Postgres has a full-text search built in, so we need no second system for it. It stores the words of each product in an index, like the pages at the end of a book that list where each word appears.

- **Word forms count as one.** "lamps" finds "lamp", and "des la" finds "Desk lamp" while somebody is still typing.
- **The name is worth more than the description,** so a lamp comes before a shade that fits lamps.
- **Signs are thrown away.** In a question to Postgres, `&` and `!` are commands, so a customer must never send them.
- **How fast?** With 20,000 products, 4 ms for a rare word and 11 ms for one that 2,857 products have (17 December 2026, one laptop).

**What it cannot do:** it does not forgive typing mistakes, and it knows only English. If customers need that, a search engine such as OpenSearch is the next step. It costs a second copy of the data that must be kept up to date.

**Price limits compare plain numbers.** If prices came in several currencies, 100 yen would look more expensive than 2 dollars. All our prices are in dollars.
