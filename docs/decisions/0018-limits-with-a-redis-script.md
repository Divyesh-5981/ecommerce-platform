# 0018. Request limits with a short script inside Redis

**Status:** Accepted, 17 December 2026

**Chosen:** a token bucket as a Lua script of about ten lines. The gateway calls it, and Redis runs it. The buckets have their own small Redis.

**Also considered:** Bucket4j, the rate limit filter of Spring Cloud Gateway (which uses Bucket4j), the Redis command `INCREX`, Resilience4j, and a limit in a load balancer.

**Why not Bucket4j:** it was our first choice, until we measured it. It reads the bucket, changes it, and writes it back only if nobody else did so in between. Otherwise it starts again. We sent 200 requests for one bucket at the same moment, and the slowest waited 0.9 seconds. We only wait 100 ms for Redis and then let a request pass. So a caller could have switched off the limits with enough requests at once. Redis runs a script from start to end without a break, so there is nothing to repeat.

**Why not `INCREX`:** Redis has it since 8.8, and one command would replace our script. But managed services such as Amazon ElastiCache do not have it, and we may need one in Phase 9. It also counts in fixed windows: someone can use a full window at its end and the next one right after, so twice the limit.

**Why not Resilience4j:** its limiter counts inside one program. With several gateways, each would count alone.

**Why a third Redis:** the cache belongs to Catalog, and the store belongs to Cart. The gateway must not depend on either. It uses about 10 MB.

**When Redis is gone, requests pass.** For a login or a payment we would decide the other way round.

**We change this when** the shop runs behind a cloud load balancer that can limit by customer. Until then, it only knows IP addresses.
