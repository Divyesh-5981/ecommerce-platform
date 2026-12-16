# Phase 2: what we built and why

The [design](../architecture/cart-service.md) has the diagrams. This file explains the choices.

## 2.1 A shared library

- **What:** `libs/service-support` holds the error format, API versioning and Redis safety settings. `libs/service-test-support` holds the architecture rules.
- **Why:** all services promise the same error format. Copies would slowly become different.
- **How it works:** the library names its classes in an `AutoConfiguration.imports` file. Spring Boot reads that file at startup. A service adds the dependency and gets the behaviour, with no code of its own.
- **Best practice in production?** Yes for technical code. No for business classes. If Cart and Catalog shared one `Product` class, every Catalog change would force a new Cart release.
- **Common mistake:** a "common" library that grows until every service depends on every other one.
- **What went wrong:** after the move, the build was green but the architecture tests had stopped running. Only the number of tests showed it. We now check the count after a refactor, and broke two rules on purpose to see them fail.
- **Interview angle:** "What would you share between microservices?"

## 2.2 Look up many products in one call

- **What:** `GET /api/v1/products/lookup?ids=a,b,c`, for 1 to 50 ids.
- **Why:** a cart with 20 products would otherwise need 20 calls. That is the N+1 problem again, but over the network, where each call costs much more than a query.
- **How it works:** products that are gone are left out of the answer. The caller compares and sees what is missing.
- **Best practice in production?** Yes. Always set a limit, or one request can ask for everything.
- **Common mistake:** answering 404 for the whole list because one product is gone.
- **Interview angle:** "How do you avoid chatty services?"

## 2.3 Cache products in Redis

- **What:** Catalog keeps a product in Redis for 60 seconds after someone reads it. This pattern is called **cache-aside**: look in the cache, and if it is not there, ask the database and store the answer.

Think of a sticky note on your monitor. It is faster than opening the filing cabinet. But when the file changes, somebody must throw the note away.

| Question | Our answer |
|---|---|
| When is the note thrown away? | After an update or archive is **committed**. Any earlier, another request could read the old row and write the old note again |
| Can it still be wrong? | Yes. A slow read that overlaps an update can store the old product. The 60 second limit ends that |
| What if Redis is down? | We log it and ask the database. A cache makes us faster, and must never make us fail |
| What if `ProductResponse` changes in a release? | We raise the number in the cache name `products-v1`, so new code never reads old entries |
| Which reads skip the cache? | The lookup. Carts and orders need the real price |

- **Best practice in production?** Yes, but only after measuring. Our product query is already fast. Here the cache is for learning the pattern, and to protect the database under heavy load.
- **Common mistakes:** no expiry. Counting Redis in readiness, so a lost cache takes the whole shop down.
- **Interview angle:** "How do you keep a cache correct?" The honest answer is that you limit how long it is wrong.

## 2.4 The cart in Redis

- **What:** one Redis hash per customer, from product id to quantity. A hash is a small map stored under one key.
- **Why no prices:** they would be old. We ask Catalog each time.
- **Why "set to 3" and not "add 3":** if the network loses our answer, the client sends the request again. "Set to 3" twice is still 3. Such a request is called **idempotent**.

The limit of 50 products needs care:

| Wrong way | Right way |
|---|---|
| Count the products, then add one. Two requests both see 49 and both add | A small script inside Redis counts and adds. Redis runs a script without interruption |

This is the duplicate SKU problem from Phase 1 in new clothes: check and write must be one step.

- **Best practice in production?** Yes. Our Redis writes to disk about once a second, so a crash can lose the last second of changes. Fine for a cart, not for a payment.
- **Common mistake:** keeping carts in a Redis that drops data when it is full.
- **Interview angle:** "Why Redis for carts? What if it restarts?"

## 2.5 Calling Catalog safely

Three tools, each for another problem:

| Tool | Like | Problem it solves | Our setting |
|---|---|---|---|
| Timeout | Hanging up when nobody answers | A slow service makes us slow | 300 ms to connect, 800 ms to answer |
| Retry | Calling once more after a bad line | One short failure | Once, after about 100 ms |
| Circuit breaker | Not calling a shop that is closed | Wasting time, and loading a service that is already in trouble | Opens when half of the last 20 calls failed, and tries again after 10 s |

- **Why random delay (jitter):** if 1,000 clients fail together and all wait exactly 100 ms, they hit Catalog together again.
- **Order:** the retry is outside the breaker. Every try is counted, and once the breaker is open, the retry does not call again.
- **What we never retry:** a 4xx answer. Our request was wrong, and it will be wrong again.
- **Best practice in production?** Yes. The numbers are a starting point. Real ones come from measured response times.
- **Common mistakes:** no timeout at all. Retrying in every layer: three layers with three tries each make 27 calls.
- **What went wrong:** we listed the exceptions that mean "Catalog is down". An answer that broke off halfway threw a different one, so the customer got a 500. A test that sends the answer drop by drop found it. The rule is now reversed: every failed call is an outage, except a 4xx.
- **Interview angle:** "The service you call is slow. What happens to yours?"

## 2.6 Breaking it on purpose

Measured on the running containers:

| What we did | What the customer got |
|---|---|
| Stopped Catalog | The cart without prices. Up to 1.8 s for the first few requests, then about 6 ms once the breaker opened |
| Froze Catalog, so it never answers | The cart without prices. 1.7 s for the first three requests, then about 10 ms |
| Stopped or froze the cache | Normal product pages. 0.3 s when frozen |
| Restarted the cart's Redis | The cart was still there |
| Stopped the cart's Redis | 503 at once. It first answered 500, which we fixed |
| Froze the cart's Redis | 503 in 0.5 s |

Do not expect a dead service to refuse at once. When a container is gone, nobody may be left to say no, so you wait just as you do for a frozen one. Only a timeout saves you.

We also removed nine protections one at a time in a copy of the code. Seven were caught by a test. Two were not: removing the cache entry only after the commit, and failing at once without Redis. Both have a test now.

**A measuring trap:** on this Windows machine `localhost` adds 0.2 s to every call, because it tries IPv6 first. Use `127.0.0.1` when you measure.

## Known limits

- `LEARNING SHORTCUT`: the customer comes from an `X-Customer-Id` header, so anyone can read any cart. Phase 3 takes it from the login token.
- Each copy of Cart has its own breaker. With ten copies, each must find out by itself that Catalog is down.
- If a popular product leaves the cache, many requests can ask the database for it together. This is called a **cache stampede**. For us it is one fast query, so we leave it.
- If Catalog runs more than 800 ms for healthy requests, customers lose prices although nothing is broken. Phase 6 adds the metrics to see that.
