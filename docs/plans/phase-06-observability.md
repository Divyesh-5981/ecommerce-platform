# Phase 6: Logs, metrics and tracing

**Goal:** we learn about a problem from an alert, not from a customer. From the alert to the cause takes minutes.

**Design:** [observability.md](../architecture/observability.md)

| Step | What we add | What you learn |
|---|---|---|
| 6.1 | Metrics on a second port, and our own business numbers | Counters, gauges, histograms, and why ids are not labels |
| 6.2 | Traces over HTTP, Kafka and our two jobs | How a trace id travels, and where it gets lost |
| 6.3 | JSON logs, collected from outside the service | Why a service does not send its own logs |
| 6.4 | Prometheus, Tempo, Loki, Grafana, a dashboard and tested alerts | What deserves an alert |
| 6.5 | Failure tests on the running system | Each alert must fire, and losing the tools must not hurt |

## Not in this phase

- **Limits on requests per customer.** They need the numbers that we start to collect now. They come first in Phase 7.
- Traces of single SQL statements. We add them when a trace shows a slow database and we cannot tell why.
- Metrics of Postgres, Kafka and Redis themselves. The services already show when one of them is slow.
