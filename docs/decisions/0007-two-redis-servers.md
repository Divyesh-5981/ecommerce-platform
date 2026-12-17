# 0007. Two Redis servers with different settings

**Status:** Accepted, 16 December 2026. [Decision 18](0018-limits-with-a-redis-script.md) adds a third server for request limits.

**Chosen:** Redis 8.12, as two servers. One for caching: memory only, drops the least used entries when full. One for carts: saved to disk, refuses writes when full instead of dropping data.

**Also considered:** one shared Redis, carts in Postgres, and Valkey.

**Why two:** the setting that decides what to drop applies to a whole server. With one server, a busy cache could push out customer carts.

**Why not Postgres for carts:** it would work, and for a small shop it is a fair choice. Carts change often, expire by themselves and need no joins, which suits Redis. We also want to learn it.

**Why not Valkey:** it started as a copy of Redis and speaks the same protocol, so our code would run on either. Redis is the name employers ask for. We compare again for AWS in Phase 9.
