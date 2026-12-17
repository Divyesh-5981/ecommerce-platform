# E-commerce Platform

[![CI](https://github.com/Divyesh-5981/ecommerce-platform/actions/workflows/ci.yaml/badge.svg)](https://github.com/Divyesh-5981/ecommerce-platform/actions/workflows/ci.yaml)

The backend of an online shop, built as seven Java services. A customer logs in, fills a cart, orders and pays, and gets an email. If the payment is refused, the stock goes back.

The main question of this project: **what happens to an order when something breaks halfway?**

> In the hardest test, 24 customers order nonstop while services, Kafka and the database are killed in turn. Then orders, stock, payments and emails are compared. **29,512 orders, and everything matched.** [How the test works](docs/architecture/testing.md#the-storm)

This is a learning project. There are no real customers, no real money moves, and no real email is sent. It runs on one laptop. All numbers here were measured there.

## How it works

```mermaid
flowchart LR
    Customer([Customer]) --> Gateway[API Gateway<br/>login check, limits]
    Gateway --> Catalog & Cart & Order
    Order <--> Kafka{{Kafka}}
    Kafka <--> Inventory & Payment
    Kafka --> Notification
    Payment --> Provider[Payment provider<br/>stand-in]
    Notification --> Mail[Email]
```

1. Order saves the order and, in the same transaction, the message about it. So neither can exist without the other.
2. Inventory locks the stock row and reserves the items. The last one is sold only once.
3. Payment charges the card. If no answer comes, it asks again with the same key, so nobody pays twice.
4. If the stock is gone or the card is refused, Order cancels, and what was reserved goes back.

Each service has its own data. They use REST when they need an answer now, and Kafka when something has happened. Some calls are left out of the picture. The [system overview](docs/architecture/overview.md) has all of them.

## What is inside

| Area | Used |
|---|---|
| Services | Java 25, Spring Boot 4.2, Spring Cloud Gateway, JPA, Flyway |
| Data and messages | PostgreSQL 18, Redis 8, Kafka 4 |
| Security | Keycloak (OAuth 2, OpenID Connect), request limits for each customer |
| When something fails | Saga, outbox, idempotent consumers, retries, circuit breakers |
| Tests | JUnit, Testcontainers, WireMock, Pact, end-to-end tests. 342 tests run in each build |
| Seeing what happens | Prometheus, Loki, Tempo, Grafana, nine alerts |
| Running it | Docker Compose, Kubernetes (kind, Kustomize), GitHub Actions |

## What I learned

- **A message can arrive twice, and an answer can get lost.** You can't prevent it. You can make sure that the second time changes nothing.
- **A test that never failed has proved nothing.** One security scan had not read the images at all. Since then, each important check must turn red once before it counts.
- **A frozen service is worse than a dead one.** A dead one refuses at once. A frozen one keeps everybody waiting, so each call needs a time limit.
- **A connection timeout below one second turns each lost network packet into an error.** In Kubernetes, 1 of 685,000 requests failed for this reason.
- **For a shop of this size, one program would be the better choice.** I chose microservices to learn their problems. The [first decision](docs/decisions/0001-microservices.md) says so.

**What is missing for real use:** backups, encryption between the services, refunds, and a real cloud. The [list of gaps](docs/interview/gaps-and-weaknesses.md#the-short-list) says what I would do about each.

**How it was built:** an AI coding agent wrote most of the code, under [written rules](docs/engineering-standards.md). The [decisions](docs/decisions/README.md) say why each part is the way it is.

## Run it

You need Docker.

```
cp .env.example .env
docker compose up --build --wait
./scripts/smoke-test.sh
```

| Open | What it is | Login |
|---|---|---|
| http://localhost:8000/swagger-ui.html | The API | `alice`, `bob`, or the admin `adam` |
| http://localhost:8025 | All emails of the shop | None |
| http://localhost:3001 | Grafana: numbers, logs and traces | `admin` |
| http://localhost:8180 | Keycloak | `admin` |

All passwords are in your `.env` file. An order needs a payment method: `pm_card_visa` works, and `pm_card_visa_chargeDeclined` is refused.

To start again from zero, run `docker compose down --volumes`. This deletes all local data.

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

You need JDK 25, with `JAVA_HOME` pointing to it, and Docker. Maven is downloaded for you.

| Command | What it does |
|---|---|
| `./mvnw verify` | Builds everything and runs all tests that need no running shop |
| `./mvnw verify -pl tests/end-to-end -DskipITs=false` | Goes through the running shop like a customer. In Kubernetes, set `SHOP_RUNS_IN=kubernetes` first |
| `./scripts/check-monitoring.sh` | Follows one order through numbers, logs and traces |
| `./scripts/storm.sh` | Kills everything in turn while customers order. Takes six minutes. Only with Docker Compose |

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
| Learning notes: [Catalog](docs/learning/phase-01-catalog.md), [Cart](docs/learning/phase-02-cart.md), [Login and gateway](docs/learning/phase-03-login-and-gateway.md), [Order and Inventory](docs/learning/phase-04-order-and-inventory.md), [Payment and Notification](docs/learning/phase-05-payment-and-notification.md), [Observability](docs/learning/phase-06-observability.md), [Limits, tests and pipeline](docs/learning/phase-07-limits-tests-pipeline.md), [Kubernetes](docs/learning/phase-08-kubernetes.md), [Interview pack](docs/learning/phase-10-interview-pack.md) | Each step in plain words |
| Interview preparation: [Presenting the project](docs/interview/presenting-the-project.md), [Gaps and weaknesses](docs/interview/gaps-and-weaknesses.md), [Catalog](docs/interview/phase-01-catalog.md), [Cart](docs/interview/phase-02-cart.md), [Login and gateway](docs/interview/phase-03-login-and-gateway.md), [Order and Inventory](docs/interview/phase-04-order-and-inventory.md), [Payment and Notification](docs/interview/phase-05-payment-and-notification.md), [Observability](docs/interview/phase-06-observability.md), [Limits, tests and pipeline](docs/interview/phase-07-limits-tests-pipeline.md), [Kubernetes](docs/interview/phase-08-kubernetes.md) | How to talk about what we built |
