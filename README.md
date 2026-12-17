# E-commerce Platform

An online shop backend built as Java microservices: browse products, fill a cart, place an order, pay.

**Status:** Phase 8 of 10 is done. Customers log in, fill a cart, order and pay, and get an email. If the payment is refused, the stock goes back. No real money moves and no real email is sent. Every order can be followed through all services, and nine alerts watch the shop. One customer cannot take it from the others. In a local Kubernetes cluster, it gets a new version while customers buy. Next is AWS.

## Run it

You need Docker.

```
cp .env.example .env
docker compose up --build --wait
./scripts/smoke-test.sh
```

Then open the [API docs](http://localhost:8000/swagger-ui.html). Keycloak is at http://localhost:8180. The shop has three users, `alice`, `bob` and the admin `adam`. All passwords are in your `.env` file. Emails from the shop arrive at http://localhost:8025.

Grafana shows what happens inside: http://localhost:3001, user `admin`. `./scripts/check-monitoring.sh` follows one order through numbers, logs and traces. The [observability page](docs/architecture/observability.md) explains the rest.

Orders need a payment method. `pm_card_visa` works, and `pm_card_visa_chargeDeclined` is refused.

If you ran an older version before, add the new lines from `.env.example` to your `.env` file. Then create the new databases, and let Keycloak read its new settings:

```
docker compose up --detach --wait postgres
docker compose exec postgres sh /docker-entrypoint-initdb.d/create-databases.sh
docker compose up --detach --force-recreate keycloak
```

Orders from before Phase 5 have no payment, so they stay `STOCK_RESERVED`, and the alert `OrdersAreStuck` reports them. To start empty instead, run `docker compose down --volumes`. This deletes all local data.

## Run it in Kubernetes

You also need [kind](https://kind.sigs.k8s.io/) and `kubectl`, and about 8 GB of free memory for Docker. The cluster uses the same ports, so stop the other one first:

```
docker compose build
docker compose stop
./scripts/kubernetes.sh up
./scripts/smoke-test.sh
```

`./scripts/kubernetes.sh down` deletes the cluster with all its data. The [Kubernetes page](docs/architecture/kubernetes.md) explains what is inside.

## Build and test it

You need JDK 25, with `JAVA_HOME` pointing to it, and Docker for the tests. Maven is downloaded for you.

```
./mvnw verify
```

With the shop running, this goes through it like a customer. It stops and starts the payment service for a moment:

```
./mvnw verify -pl tests/end-to-end -DskipITs=false
```

In Kubernetes, set `SHOP_RUNS_IN=kubernetes` first.

## Documents

| Read this | To learn |
|---|---|
| [System overview](docs/architecture/overview.md) | The services and how they talk |
| [Checkout flow](docs/architecture/checkout-flow.md) | What happens when an order succeeds or fails |
| [Observability](docs/architecture/observability.md) | Metrics, traces, logs and alerts |
| [Request limits](docs/architecture/request-limits.md) | How one caller cannot take the shop from the others |
| [Testing and pipeline](docs/architecture/testing.md) | Which test finds which mistake |
| [Kubernetes](docs/architecture/kubernetes.md) | What runs where, and what happens when something breaks |
| [Roadmap](docs/plans/roadmap.md) | The phases and the order we build them in |
| [Engineering standards](docs/engineering-standards.md) | The rules every change must meet |
| [Decisions](docs/decisions/README.md) | What we chose, what we rejected, and why |
| Learning notes: [Catalog](docs/learning/phase-01-catalog.md), [Cart](docs/learning/phase-02-cart.md), [Login and gateway](docs/learning/phase-03-login-and-gateway.md), [Order and Inventory](docs/learning/phase-04-order-and-inventory.md), [Payment and Notification](docs/learning/phase-05-payment-and-notification.md), [Observability](docs/learning/phase-06-observability.md), [Limits, tests and pipeline](docs/learning/phase-07-limits-tests-pipeline.md), [Kubernetes](docs/learning/phase-08-kubernetes.md) | Each step in plain words |
| Interview questions: [Catalog](docs/interview/phase-01-catalog.md), [Cart](docs/interview/phase-02-cart.md), [Login and gateway](docs/interview/phase-03-login-and-gateway.md), [Order and Inventory](docs/interview/phase-04-order-and-inventory.md), [Payment and Notification](docs/interview/phase-05-payment-and-notification.md), [Observability](docs/interview/phase-06-observability.md), [Limits, tests and pipeline](docs/interview/phase-07-limits-tests-pipeline.md), [Kubernetes](docs/interview/phase-08-kubernetes.md) | Questions and answers about what we built |
