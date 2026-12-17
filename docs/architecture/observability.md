# Observability

**Observability** means that we can see from the outside what happens inside the running system. It answers three questions, and each one needs a different tool.

| Question | We look at | What it is | Tool |
|---|---|---|---|
| Is something wrong? | Metrics | Numbers over time, such as errors per minute | Prometheus |
| Where is it wrong? | Traces | The path of one request through all services, with times | Tempo |
| Why is it wrong? | Logs | What the code wrote down at that moment | Loki |

Grafana shows all three. Alertmanager sends an email when a number is bad for too long.

## How the data flows

```mermaid
flowchart LR
    Services[Seven services]
    Services -->|traces, sent by the service| Tempo
    Prometheus -->|asks every 15 s| Services
    Services -->|console| Docker[Docker logs]
    Alloy[Alloy<br/>collects logs] --> Docker
    Alloy --> Loki
    Prometheus -->|alert| Alertmanager -->|email| Mailbox
    Grafana --> Prometheus
    Grafana --> Tempo
    Grafana --> Loki
```

**No service needs any of this to work.** If Tempo is down, traces are lost and orders go on. If Loki is down, Docker still has the logs.

## One trace for one order

A trace id travels in the header `traceparent`, over HTTP and over Kafka. Spring does both for us, but our orders have two gaps where it would get lost.

```mermaid
sequenceDiagram
    participant C as Customer
    participant O as Order
    participant T as Table outbox
    participant J as Outbox job
    participant I as Inventory
    C->>O: POST /orders (trace 4bf9)
    O->>T: message and trace 4bf9
    O-->>C: 202
    Note over T,J: The job runs later, outside any request
    J->>T: read the row
    J->>I: message with header trace 4bf9
    Note over I: continues trace 4bf9
```

| Gap | Why | What we do |
|---|---|---|
| Outbox | A job sends the message, and the job knows nothing about the request | The row keeps the trace id, and the job copies it into the message header |
| Payment | A job charges the card, sometimes hours later | The payment keeps the trace id. Every try becomes part of the trace |

## What we measure

Spring and its libraries already count requests, errors, times, database connections, memory and Kafka work. We add only what a library cannot know:

| Metric | Service | Meaning |
|---|---|---|
| `orders_decided_total` | Order | Finished orders, by outcome |
| `orders_oldest_undecided_age_seconds` | Order | How long the oldest open order has been waiting |
| `payments_oldest_pending_age_seconds` | Payment | The same for payments |
| `payments_needing_review` | Payment | Payments that a person must check |
| `outbox_oldest_age_seconds` | All with an outbox | How long the oldest message has been waiting to be sent |
| `messages_set_aside_total` | All that listen | Messages moved to a dead letter topic |
| `requests_refused_total` | Gateway | Requests over a limit, by limit |
| `requests_unlimited_total` | Gateway | Requests that passed without a check, because Redis did not answer |

**The age of the oldest, not the number of waiting ones.** A thousand orders that wait for two seconds are a good day. One order that waits for an hour is a problem. A count cannot tell these apart.

**No ids in metrics.** Each new value of a label is a new time series that Prometheus must keep. One series per order would fill its memory. Ids belong in logs and traces.

## Alerts

An alert means that a person must do something. Everything else is a dashboard.

| Alert | When | First thing to do |
|---|---|---|
| `ServiceDown` | A service does not answer for 1 minute | Look at its last log lines |
| `DatabaseIsGone` | A service has no database connection for 1 minute. The numbers about orders, payments and messages are then missing too | Check Postgres |
| `OrdersAreStuck` | An order is undecided for 5 minutes | Open its trace and see where it stops |
| `MessagesAreNotSent` | A message waits in an outbox for 2 minutes | Check Kafka |
| `MessageSetAside` | A message went to a dead letter topic | Read the error in the log, fix it, send the message again |
| `PaymentNeedsReview` | A payment has no clear answer after 20 hours | Compare it with the records of the provider |
| `LimitsAreOff` | Requests have passed without a limit for 2 minutes | Check the Redis `limit-store` |
| `ManyErrors` | More than 5% of requests, and more than 5 requests, fail with 5xx for 5 minutes | See which service the errors come from |
| `SlowAnswers` | 5% of requests take longer than 1 second for 5 minutes | Open a slow trace |

The rules are in `docker/monitoring/prometheus/alerts.yaml`. They have tests in `alerts-test.yaml`, and the pipeline runs them with `scripts/test-alerts.sh`.

After the smoke test, `scripts/check-monitoring.sh` follows a paid order from its log line to its trace.

**Known limit:** if Prometheus or Alertmanager is down, nobody is told. Production sends a regular "I am alive" signal to a service outside, which calls when the signal stops.

## Who can see the metrics

Metrics and health details are on a second port, such as 9084 for Order. The gateway never forwards to it, and Compose does not publish it. The main port only has `/livez` and `/readyz`, which say "up" or "down" and nothing else. They are on the main port on purpose: a second port could answer while the real one is stuck.

## Logs

- In containers, each log line is JSON, so Loki can search by field. On your machine, it stays plain text.
- Each line of a request has its `traceId`. An unexpected error also gives the `traceId` to the client. With this one value, support finds everything.
- A duplicate that we expect and answer with 409 writes no line. Only what we did not expect is a warning.
- We never log tokens, card references, email addresses or message contents.

## Addresses

| What | Where |
|---|---|
| Grafana | http://localhost:3001, user `admin`, password in `.env` |
| Prometheus | http://localhost:9090 |
| Alertmanager | http://localhost:9093 |
| Alert emails | http://localhost:8025 |
