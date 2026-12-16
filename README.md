# E-commerce Platform

An online shop backend built as Java microservices: browse products, fill a cart, place an order, pay.

**Status:** Phase 5 of 10 is done. Customers log in, fill a cart, order and pay, and get an email. If the payment is refused, the stock goes back. No real money moves and no real email is sent. Logs, metrics and tracing come next.

## Run it

You need Docker.

```
cp .env.example .env
docker compose up --build --wait
./scripts/smoke-test.sh
```

Then open the [API docs](http://localhost:8000/swagger-ui.html). Keycloak is at http://localhost:8180. The shop has three users, `alice`, `bob` and the admin `adam`. All passwords are in your `.env` file. Emails from the shop arrive at http://localhost:8025.

Orders need a payment method. `pm_card_visa` works, and `pm_card_visa_chargeDeclined` is refused.

If you ran an older version before, add the new lines from `.env.example` to your `.env` file. Then create the new databases, and let Keycloak read its new settings:

```
docker compose up --detach --wait postgres
docker compose exec postgres sh /docker-entrypoint-initdb.d/create-databases.sh
docker compose up --detach --force-recreate keycloak
```

Orders from before Phase 5 have no payment, so they stay `STOCK_RESERVED`. To start empty instead, run `docker compose down --volumes`. This deletes all local data.

## Build and test it

You need JDK 25, with `JAVA_HOME` pointing to it, and Docker for the tests. Maven is downloaded for you.

```
./mvnw verify
```

## Documents

| Read this | To learn |
|---|---|
| [System overview](docs/architecture/overview.md) | The services and how they talk |
| [Checkout flow](docs/architecture/checkout-flow.md) | What happens when an order succeeds or fails |
| [Roadmap](docs/plans/roadmap.md) | The phases and the order we build them in |
| [Engineering standards](docs/engineering-standards.md) | The rules every change must meet |
| [Decisions](docs/decisions/README.md) | What we chose, what we rejected, and why |
| Learning notes: [Catalog](docs/learning/phase-01-catalog.md), [Cart](docs/learning/phase-02-cart.md), [Login and gateway](docs/learning/phase-03-login-and-gateway.md), [Order and Inventory](docs/learning/phase-04-order-and-inventory.md), [Payment and Notification](docs/learning/phase-05-payment-and-notification.md) | Each step in plain words |
| Interview questions: [Catalog](docs/interview/phase-01-catalog.md), [Cart](docs/interview/phase-02-cart.md), [Login and gateway](docs/interview/phase-03-login-and-gateway.md), [Order and Inventory](docs/interview/phase-04-order-and-inventory.md), [Payment and Notification](docs/interview/phase-05-payment-and-notification.md) | Questions and answers about what we built |
