# Request limits

One caller must not be able to use up the shop for everyone else. That caller can be an attacker, but more often it is a script with a mistake in a loop.

## Token bucket

Each caller has a bucket with tokens. A request takes one token out. New tokens drop in at a steady speed until the bucket is full. If it is empty, the answer is `429 Too Many Requests`.

This fits people. They click quickly for a moment, and then they read. The size of the bucket allows the quick clicks, and the speed limits the long run.

## Who shares a bucket

| Caller | Bucket | Full | Refill |
|---|---|---|---|
| Logged-in customer | The customer id from the token | 100 requests | 5 per second |
| The same customer, placing an order | A second bucket, only for `POST /orders` | 10 orders | 10 per minute |
| Everyone without a login | The IP address. For IPv6, the first 64 bits, because one home owns all addresses behind them | 300 requests | 30 per second |

**Why these numbers?** On 17 December 2026 one machine answered about 5,000 product lists per second, and about 95 orders per second went through to the end. One customer at full speed uses 0.1% of the first and 0.2% of the second. A person who opens a page every second does not notice the limit. An IP address gets more, because an office or a mobile network can put hundreds of people behind one.

**Guests of the storefront** all arrive from its server, so they would share one bucket. The storefront sends the address of each guest in `X-Customer-Address`. Anyone can write such a header, so the gateway believes it only together with the right `X-Storefront-Key`. Without a key in the settings, it believes nobody. We do not compare the server's own address instead, because hosted storefronts have no fixed one.

All numbers are settings. We look at the dashboard and change them when real customers are refused.

## Where it happens

```mermaid
sequenceDiagram
    participant C as Customer
    participant G as Gateway
    participant R as Redis limit-store
    participant S as Service
    C->>G: POST /api/v1/orders
    G->>G: Is the token real?
    G->>R: Take one token from this customer's bucket
    alt There was one
        G->>S: the request
        S-->>C: 202
    else The bucket is empty
        G-->>C: 429, Retry-After: 6
    end
```

- **After the token check.** Before it, anyone could write somebody else's name into a token and empty their bucket.
- **In Redis, not in memory.** With three gateways, counters in memory would allow three times as much.
- **As one step.** A script inside Redis reads and changes the bucket. Two requests at the same moment cannot both take the last token.
- **In its own Redis.** Losing it only means that everyone gets a full bucket again, so it saves nothing to disk.

## When Redis is gone

The gateway lets every request pass. A limit protects the shop from a rare problem. If it stopped all customers when Redis has trouble, the protection would be the bigger problem.

A circuit breaker stops asking after a few failures, so a frozen Redis does not slow down each request. Because nobody would notice that the limits are off, the alert `LimitsAreOff` says so.

## What the client sees

```json
{"status": 429, "code": "TOO_MANY_REQUESTS", "detail": "Too many requests. Try again in 6 seconds"}
```

`Retry-After` says the same in a header, so a program can wait without reading our text. A refused order can be sent again with the same `Idempotency-Key`.

## What this does not stop

- **An attack from thousands of addresses.** It needs a service in front of us that can take that much traffic, such as AWS Shield or Cloudflare.
- **A flood of false tokens.** They get 401 before the limit, and each costs us one signature check. The same service in front stops this.
- **Password guessing.** Login happens at Keycloak, which locks an account after several wrong passwords.

In Docker Compose, all callers seem to come from one address, the one of Docker's own network. So all strangers on your machine share one bucket.
