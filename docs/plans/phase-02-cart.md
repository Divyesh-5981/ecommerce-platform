# Phase 2: Cart service

**Status:** Done, 16 December 2026. [What we learned](../learning/phase-02-cart.md)

**Goal:** a cart that stays fast and useful even when the Catalog service is slow or down.

**Design:** [cart-service.md](../architecture/cart-service.md)

| Step | What we add | What you learn |
|---|---|---|
| 2.1 | Shared technical library for errors, versioning and architecture rules | What services may share, and what they must not |
| 2.2 | Catalog: look up many products in one call | N+1 over the network |
| 2.3 | Catalog: product cache in Redis | Cache-aside, expiry, stale data, what happens when the cache dies |
| 2.4 | Cart stored in Redis | Hashes, expiry, atomic scripts, safe repeats |
| 2.5 | Calls to Catalog with timeouts, one retry and a circuit breaker | Why each is needed, and in which order |
| 2.6 | Both services in Compose, with failure tests | Giving a smaller answer instead of an error |

## Not in this phase

Login. Until Phase 3 the customer was named by a request header. Stock checks come in Phase 4.
