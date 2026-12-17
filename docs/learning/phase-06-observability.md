# Phase 6: what we built and why

The [design](../architecture/observability.md) has the diagrams, the metrics and the alerts.

## Words you need first

| Word | Meaning |
|---|---|
| Metric | A number that we write down again and again, such as "requests so far" |
| Counter | A metric that only goes up, like the distance in a car. We look at how fast it grows |
| Gauge | A metric that goes up and down, like the fuel gauge |
| Histogram | Counts how many requests took less than 50 ms, less than 100 ms, and so on |
| Label | A property of a metric, such as `service="order-service"` |
| Trace | The path of one request through all services |
| Span | One part of a trace: one call, with a start and an end |
| Sampling | Keeping only a part of the traces, for example one in ten |
| Percentile | "The slowest 5%" or p95: 95 of 100 requests were faster than this |

## 6.1 Metrics

Think of a doctor. Metrics are pulse and temperature: quick, cheap, always there. They say that something is wrong, not what.

- **What:** each service offers its numbers at `/actuator/prometheus`. Prometheus collects them every 15 seconds.
- **Why does Prometheus ask, and the service not send?** If nobody answers, we know that the service is down. If a service stops sending, it may just be quiet.
- **A second port:** metrics tell an attacker a lot. They are on port 908x, which the gateway never forwards to. The main port only says "alive" and "ready".
- **Age, not number:** we measure how long the *oldest* order has been waiting. A thousand orders that wait for two seconds are a good day. One that waits for an hour is a problem. A count cannot tell these apart.

| Wrong way | Right way |
|---|---|
| A label with the order id | Labels with few values, such as the service or the outcome. Each new value is a new series that Prometheus keeps in memory |
| The average response time | The slowest 5%. Nine fast answers hide one terrible one |
| Return 0 when the database does not answer | Return "unknown". Zero would mean that all is well |
| Create a counter at the first error | Create it at 0 when the service starts. Prometheus cannot see an increase in a number that was not there |

- **Best practice in production?** Yes. With many copies, Kubernetes tells Prometheus where they are. Our fixed list is enough for Compose.
- **Interview angle:** "What would you measure in a service, and why?"

## 6.2 Traces

Think of a parcel. At each stop, someone scans the same number. Later you can see the whole journey, and where it waited.

- **What:** one order is one trace, from the click to the email: 7 services, 17 parts.
- **How it works:** the trace id travels in a header called `traceparent`, over HTTP and over Kafka. Spring adds and reads it for us.
- **Where it got lost:** twice. The outbox job sends messages later, and the payment job charges later. Both run outside the request, so they know nothing about it. Now the row in the table keeps the trace id, and the job continues with it.
- **The gateway ignores trace ids from outside.** A stranger could otherwise choose the ids that we search for.
- **Best practice in production?** Yes, but with sampling. We keep every trace because we have few requests.
- **Common mistake:** creating a `RestClient` with `RestClient.create()`. Only the builder that Spring gives you passes the trace on.
- **Interview angle:** "How do you follow a request through asynchronous messages?"

## 6.3 Logs

- **What:** in a container, each line is JSON with a `traceId`. Alloy reads the output of all containers and gives it to Loki.
- **Why does the service not send its logs itself?** A slow log server could slow it down. And the last lines before a crash would be lost, which are the ones we need most.
- **An error gives the client the `traceId`.** A customer can send it to support, and support finds every line and the whole trace.
- **Only a few lines, but useful ones:** each step of an order is one line. An expected duplicate is none.
- **`LEARNING SHORTCUT`:** Alloy uses the Docker socket, and whoever has this socket controls the whole Docker server. In Kubernetes a collector on each node only reads log files.
- **Interview angle:** "A customer says that their order failed at 14:32. How do you find out why?"

## 6.4 Dashboard and alerts

- **The dashboard asks questions from top to bottom:** Is something wrong? Do customers notice? Which service? Is it at its limit? Why?
- **An alert needs an action.** Each of our eight alerts says what to do first. If there is nothing to do, it belongs on the dashboard.
- **Alerts are code, so they have tests.** `promtool` plays made-up numbers against the rules. We also changed each rule on purpose, and the tests noticed every change.
- **Best practice in production?** Yes, except for one gap: if Prometheus itself is down, nobody is told. Production sends a regular "I am alive" signal to a service outside, and that calls when the signal stops.
- **Common mistake:** an alert for a busy processor. Busy is not broken. Alert on what customers notice.
- **Interview angle:** "What makes a good alert?"

## 6.5 Breaking it on purpose

**Losing the monitoring.** Nobody may notice when it is gone, so we tried it while reading products 3,000 times:

| Monitoring | Half of all answers within | 95% within | Errors |
|---|---|---|---|
| Works | 3.1 ms | 4.5 ms | 0 |
| Tempo and Loki are frozen | 2.3 ms | 3.6 ms | 0 |
| All six tools are stopped | 1.6 ms | 2.6 ms | 0 |

**Each alert, with a real problem:**

| What we did | Alert | After |
|---|---|---|
| Sent a message that nobody can read | `MessageSetAside` | under 1 minute |
| Froze the provider and made a payment 21 hours old | `PaymentNeedsReview` | under 1 minute |
| Stopped Notification | `ServiceDown` | 1.7 minutes |
| Stopped Postgres | `DatabaseIsGone` | 1.6 minutes |
| Stopped Kafka with an order on its way | `MessagesAreNotSent` | 2.7 minutes |
| | `OrdersAreStuck` | 5 minutes |
| Froze Catalog | `ManyErrors`, `SlowAnswers` | 7.7 minutes |

Each one sent an email, and another one when the problem was over. The last two are slow on purpose: a short hiccup should not wake anybody.

**Under load.** 24 customers order nonstop, while Order, Payment, Inventory and Kafka are killed and the provider freezes. Every request is traced:

| What we compared | Result |
|---|---|
| 16,355 orders against stock, payments, charges and emails | Everything matches |
| 40,847 finished orders in the database against the lines in Loki | No line is missing |
| The traces of 300 random paid orders | 299 are complete. One misses three parts of Order, most likely because we killed Order before it sent them |

Without kills, about 95 orders per second were decided. In Phase 5 it was about 110. Measuring has a price, but we have not checked how much of the difference it causes.

## What went wrong, and what it taught us

- **The first alert was real.** A minute after the start, it reported three orders from Phase 4 that had been waiting for seven hours. We had written about them in the README and forgotten them. Numbers do not forget.
- **No alert for a missing database.** We stopped Postgres, and every service was "up". Their numbers were "unknown", so all alerts about orders stayed silent. `DatabaseIsGone` closes this gap.
- **Slow is not dead.** Without its database, Payment needs 9 seconds to give its numbers, because three of them wait 3 seconds each. Prometheus gives up after 10 by default. A little more, and it would report the wrong problem.
- **The monitoring lost half of the traces in silence.** Tempo keeps 10,000 traces open at once and throws the rest away. The services got no error. We only saw it because we compared the traces of random orders with the database. Now the limit is 100,000.
- **A search that killed Tempo.** Programs written in Go clean up memory late if nobody tells them the limit. Looking up 60 traces took 2.5 GB. With `GOMEMLIMIT` it takes 0.6 GB.
- **A memory plan that did not add up.** Java could use 384 MB of 512 for objects, and needs 225 MB for code and classes. That is more than 512. Nothing had crashed yet, but the new numbers showed Order at 99%. Now a container has 640 MB, half of it for objects.
- **A rule at the wrong place.** Health checks ask Redis, and each call became a trace of its own. Our first rule removed all Redis calls, because the Redis client tells us only later which request a call belongs to. A test caught it. Now we decide when a finished trace is sent.
- **Two clocks.** A test failed because an order was 3599.999 seconds old instead of 3600. Postgres writes the time and Java compares it, and their clocks differ a little.

## Known limits

- Nobody watches the monitoring itself.
- A message in a dead letter topic must be sent again by hand. The alert goes away after 15 minutes, but the message stays there.
- A payment that needs a review has an alert, but no screen.
- Grafana forgets changes that you make in the browser. The dashboard belongs in `docker/monitoring/grafana/dashboards/shop.json`.
- At the end of this phase there was no limit on requests per customer. We used these numbers to add it in [Phase 7](phase-07-limits-tests-pipeline.md).
