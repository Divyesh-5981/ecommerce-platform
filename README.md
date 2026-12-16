# E-commerce Platform

An online shop backend built as Java microservices: browse products, fill a cart, place an order, pay.

**Status:** Phase 1 of 10 is done: the Catalog service runs, with its database, tests and pipeline.

## Run it

You need Docker.

```
cp .env.example .env
docker compose up --build --wait
./scripts/smoke-test.sh
```

Then open the API docs at http://localhost:8081/swagger-ui.html.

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
| [Phase 1 plan](docs/plans/phase-01-catalog.md) | What we build next |
| [Engineering standards](docs/engineering-standards.md) | The rules every change must meet |
| [Decisions](docs/decisions/README.md) | What we chose, what we rejected, and why |
| [Learning notes](docs/learning/phase-01-catalog.md) | Each step in plain words |
| [Interview questions](docs/interview/phase-01-catalog.md) | Questions and answers about what we built |
