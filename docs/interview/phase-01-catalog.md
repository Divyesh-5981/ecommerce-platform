# Phase 1 interview questions: Catalog

**How to structure an answer:** say the direct answer first. Then the reason. Then an example from this project. Then the trade-off. Stop there and let them ask more.

## 1. Two admins open the same product. One changes the price. A minute later the other fixes a typo and saves. What happens?

**Key points:** lost update, optimistic locking, 409, why not a database lock.

**Say it like this:** "Without protection, the second save puts the old price back and nobody notices. It is called a lost update. In our catalog each product has a version number. The client sends back the version it read. If it is old, we answer 409 and the admin reloads. I chose this over locking the row, because people leave pages open for minutes, and you cannot hold a database lock that long. The trade-off is that the second admin has to redo the edit."

**Weak answer:** "We use `@Version`, so it is handled." That misses the old page. `@Version` alone only catches two saves at the same moment, unless you also compare the version the client sent.

## 2. Two requests create the same SKU at the same moment. How do you make sure only one wins?

**Key points:** race between check and insert, unique constraint, translating the database error.

**Say it like this:** "I let the database decide. There is a unique constraint on the SKU. We just try to insert, and if that constraint fails we return 409. If you check first and then insert, there is a small gap where both checks say it is free. We have a test that fires two requests together and expects one 201 and one 409."

**Weak answer:** "I check if it exists first." Or `synchronized`, which stops working once there are two copies of the service.

## 3. The product list was fast in testing and slow in production. What do you look at?

**Key points:** number of queries, N+1, query plan, indexes, deep pages, the count query.

**Say it like this:** "First I count the queries for one request. If it grows with the page size, it is the N+1 problem. We have a test that compares the query count for one product and for three. If the count is fine, I look at the query plan to see if an index is used. We have partial indexes that contain only active products, sorted by name. Then I check for very high page numbers, because skipped rows still cost time."

**Weak answer:** "I would add a cache." A cache can hide the problem without fixing it.

## 4. The database goes down for two minutes. What do your users see, and what should not happen?

**Key points:** fail fast, 503 and not 500, liveness and readiness, recovery.

**Say it like this:** "They get a 503 within about three seconds, because we only wait three seconds for a connection. Readiness goes down, so traffic stops. Liveness stays up, so the service is not restarted for a problem it cannot fix. When the database returns, it recovers alone. I tested this by stopping the database container. The first version answered 500, so I changed it, because 503 tells the caller to try again."

**Weak answer:** "It restarts until the database is back." Restarting healthy services adds load at the worst time.

## 5. Why do you use a separate response class when it looks almost like the entity?

**Key points:** the API is a promise, tables change for other reasons, lazy loading, leaking fields.

**Say it like this:** "Because they change for different reasons. If I rename a column, clients should not notice. If I add an internal field, it must not show up in the API. It is a bit more code. But the mistake is easy to make, so an architecture test fails the build if a controller touches an entity."

**Weak answer:** "It is best practice." Always say which problem it prevents.

## 6. Why did you choose PostgreSQL 18 when 19 was already out?

**Key points:** check the whole tool chain, name the condition for changing.

**Say it like this:** "Our migration tool had only verified version 18. Version 19 would probably have worked, but it gave us nothing we needed. So we took the supported pair and wrote down when to look again. I like new versions, but for a database I want every tool around it to support it first."

**Weak answer:** "It is the one I know." Or "newest is always best."

## 7. A teammate says: skip Testcontainers, H2 is faster. What do you say?

**Key points:** false confidence, features that differ, real cost.

**Say it like this:** "H2 is faster, but it is not our database. We use partial indexes and a Postgres function that creates ids. Our duplicate SKU handling reads the name of the constraint from a Postgres error. I want those tested for real. All our tests share one container, so it costs a few seconds once. Pure logic, like our `Money` type, is tested without any database."

**Weak answer:** "H2 is bad." It is fine for some cases, just not for proving that Postgres code works.

## 8. How do you know your automatic checks work?

**Key points:** break them on purpose, a real story.

**Say it like this:** "I break each rule once and watch the build fail. It paid off. One of our checks had a wrong setting and crashed, and the plugin ignored crashes, so the build was green. A silent check is worse than none, because you stop looking. Now a crash fails the build."

**Weak answer:** "The build is green, so they work."

## Quick trade-off questions

| Question | Short answer |
|---|---|
| Version in the path or in a header? | Path. Easy to see in logs and test by hand. The cost is that the URL changes with the version |
| Page numbers or a cursor? | Page numbers, because admins jump between pages. A cursor is better for endless scrolling and huge lists |
| Delete or archive? | Archive. Old orders still point to the product. The cost is that every query must leave archived rows out |
| Why UUIDs and not 1, 2, 3? | Nobody can guess the next id or count our products. We use the time-ordered kind, because random ones slow down the index |
