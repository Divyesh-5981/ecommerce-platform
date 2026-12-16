# Catalog service (Phase 1)

## Path of one request

```mermaid
flowchart LR
    Client --> Controller[ProductController<br/>HTTP in and out]
    Controller --> Service[ProductService<br/>rules and transactions]
    Service --> Repository[ProductRepository<br/>database access]
    Repository --> Db[(Postgres)]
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
| GET | `/api/v1/products?category=&page=&size=` | One page of active products |
| GET | `/api/v1/products/{id}` | One product, or 404 |
| POST | `/api/v1/products` | 201 with the new product. 409 if the SKU exists |
| PUT | `/api/v1/products/{id}` | Updated product. 409 if someone else changed it first |
| DELETE | `/api/v1/products/{id}` | 204. Archives the product, does not remove the row |
| GET | `/api/v1/categories` | All categories |

`LEARNING SHORTCUT`: write endpoints have no login check until Phase 3. The service only runs on your machine until then. The real version allows writes only with an admin token.

## Error format

Every service returns errors in the RFC 9457 "problem details" format, which Spring supports directly.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "code": "VALIDATION_FAILED",
  "errors": [{ "field": "price", "message": "must be greater than 0" }]
}
```

`code` is our addition. Clients should react to a stable code, not to text that may be reworded.
