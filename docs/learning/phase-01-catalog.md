# Phase 1: what we built and why

Step 1.1 has [its own note](01-01-repository-skeleton.md). This file covers steps 1.2 to 1.11.

## The path of one request

```
GET /api/v1/products/{id}
      |
      v
ProductController     reads the request, knows HTTP, knows nothing about the database
      |
      v
ProductService        applies the rules, opens the transaction
      |
      v
ProductRepository     talks to Postgres
      |
      v
ProductResponse       a copy with only what the client may see
```

Think of a restaurant. The waiter takes the order but never cooks. The cook never talks to guests. The plate that leaves the kitchen is not the fridge.

## 1.2 A service that starts

- **What:** an empty Spring Boot program with two health addresses.
- **Why two:** they answer different questions. *Liveness* asks "is the program stuck?" If so, restart it. *Readiness* asks "can it take customers now?" If not, stop sending traffic but leave it running.
- **Best practice in production?** Yes.
- **Common mistake:** checking the database in liveness. Then a database outage restarts every healthy service, which makes things worse. Our database check is only in readiness.
- **Interview angle:** "What is the difference between liveness and readiness?"

## 1.3 Database and migrations

- **What:** Flyway runs numbered SQL files once each, in order.
- **Why:** every database, on your laptop or in production, gets the same changes in the same order. Hibernate only checks that the tables match. It never changes them.
- **Best practice in production?** Yes.
- **Common mistakes:** editing a migration that already ran. Creating an index on a large live table without `CONCURRENTLY`, which blocks writes. Ours runs on an empty table, so it is safe here.
- **Interview angle:** "Why not let Hibernate create the tables?"

We also put rules into the database itself, such as "price is above zero". Application code has bugs, and people run scripts by hand. The database is the last guard.

## 1.4 Get one product

- **What:** the first endpoint, the `Money` type and the architecture tests.
- **Why `Money`:** `0.1 + 0.2` is not `0.3` with `double`. `Money` uses exact decimals and carries its currency. It refuses `19.999 USD` instead of rounding it silently.
- **Best practice in production?** Yes.
- **Common mistake:** returning the database entity as JSON. A new column then appears in your public API by accident.
- **Interview angle:** "How do you store money?"

Tests use a real Postgres in a container, started by Testcontainers. An in-memory database behaves differently, so a passing test would prove little.

## 1.5 One error format

- **What:** every error has the same shape and a stable `code`.
- **Why:** clients can write one piece of error handling. They react to the code, not to text.
- **Best practice in production?** Yes. The format is a standard, RFC 9457.
- **Common mistakes:** sending a stack trace to the client. Answering 500 for everything.
- **Interview angle:** "What is the difference between 400, 409, 500 and 503?"

| Status | Meaning | Should the client try again? |
|---|---|---|
| 400 | Your request is wrong | No, fix it first |
| 409 | It clashes with the current state | After reloading |
| 500 | We have a bug | Probably useless |
| 503 | We are temporarily down | Yes, a little later |

## 1.6 List products

- **What:** pages of at most 100 products, with an optional category.
- **Why limits:** without them, one request can ask for a million rows.
- **Best practice in production?** Depends. Page numbers get slow deep into a long list, because Postgres must walk past every skipped row. We stop at page 1,000. Very large lists use a cursor instead: "give me the next 20 after this one".

We measured the queries with 200,000 test products:

| Query | Time |
|---|---|
| First page | 0.1 ms, using our index |
| 100 products after skipping 100,000 | 22 ms |
| Counting all active products | 17 ms |

So the count, not the page itself, is the first thing to fix if this list gets slow.

- **Common mistake:** the **N+1 problem**. You load 20 products with one query, then each product loads its category with another. That makes 21 queries. We load both together, and a test counts the queries.
- **Interview angle:** "Your list page is slow in production. How do you find out why?"

## 1.7 Create, update, archive

- **What:** safe writes when many people work at once.

Two dangers look similar but need different tools:

| Danger | Example | Protection |
|---|---|---|
| Old page | An admin opened the product an hour ago and saves now | The client sends the version it read, and we compare |
| Same moment | Two saves arrive together, and both pass the comparison | `@Version` makes the second database update fail |

We removed each protection in turn. A test failed each time, so both are needed.

For a duplicate SKU we do not ask "does it exist?" first. Between asking and saving, someone else can insert it. We try to save and let the unique constraint decide.

- **Best practice in production?** Yes.
- **Common mistake:** check first, then insert.
- **Interview angle:** "Two admins edit the same product. What happens?"

## 1.8 API documentation

- **What:** a page generated from the code at `/swagger-ui.html`.
- **Why:** hand-written API docs go stale.
- **Best practice in production?** Yes, but the page is often hidden from the public.
- **What went wrong:** the docs first showed `/api/1/products`. The tool copies the version text from our code, so we write `v1` there. A test now checks the paths.

## 1.9 and 1.10 Containers and Compose

- **What:** one Dockerfile for all services, and one command that starts everything.
- **Why layers:** libraries change rarely, and our code changes daily. They sit in separate layers, so a code change sends only a small part again.
- **Best practice in production?** Yes for the image: no root user, read-only files, memory limit. Compose itself is for development. Production uses something like Kubernetes or ECS.
- **Common mistake:** waiting for the database container to *start* instead of to be *ready*.
- **Interview angle:** "How do you make a container image safer?"

We tested failures on the running system:

| What we did | Result |
|---|---|
| Stopped the database while the service ran | Clients got 503, liveness stayed up, and it recovered without a restart |
| Started the service without a database | It stopped, was restarted automatically, and worked once the database was back |

Before this test the service answered 500 in an outage, and nothing restarted it after a failed start. Both are fixed.

## 1.11 Pipeline

- **What:** GitHub builds, tests, scans for secrets and calls every endpoint on each push to `main` and each pull request.
- **Why:** "works on my machine" is not proof.
- **Best practice in production?** Yes. Outside actions are pinned to an exact commit, because a tag can be moved to different code.
- **Interview angle:** "What does your pipeline check, and in what order?" Fast checks go first, so mistakes show up early.

## Known limits

- `LEARNING SHORTCUT`: anyone who can reach the service can change products. Phase 3 adds login and roles.
- `/api/1/products` works as well as `/api/v1/products`, because Spring reads both as version 1. Access rules in Phase 3 must cover both.
- Every list request also counts all matching rows. That is fine for thousands of products, not for many millions.
