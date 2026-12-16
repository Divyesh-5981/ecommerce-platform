# E-commerce Platform

An online shop backend built as Java microservices: browse products, fill a cart, place an order, pay.

**Status:** Phase 3 of 10 is done. Customers log in with Keycloak, admins manage products, and one gateway stands in front of Catalog and Cart.

## Run it

You need Docker.

```
cp .env.example .env
docker compose up --build --wait
./scripts/smoke-test.sh
```

Then open the [API docs](http://localhost:8000/swagger-ui.html). Keycloak is at http://localhost:8180. The shop has three users, `alice`, `bob` and the admin `adam`. All passwords are in your `.env` file.

If you already had a `.env` file, add the new lines from `.env.example` first.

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
| Learning notes: [Catalog](docs/learning/phase-01-catalog.md), [Cart](docs/learning/phase-02-cart.md), [Login and gateway](docs/learning/phase-03-login-and-gateway.md) | Each step in plain words |
| Interview questions: [Catalog](docs/interview/phase-01-catalog.md), [Cart](docs/interview/phase-02-cart.md), [Login and gateway](docs/interview/phase-03-login-and-gateway.md) | Questions and answers about what we built |
