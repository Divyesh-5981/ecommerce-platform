# Phase 1: Catalog service

**Status:** done on 16 December 2026, except that the pipeline has not run on GitHub yet.

**Goal:** one service built properly from empty folder to container, with tests and a pipeline. Every later service copies its shape, so we fix bad patterns here before we move on.

**Design:** [catalog-service.md](../architecture/catalog-service.md)

**Rules:** [engineering-standards.md](../engineering-standards.md). Each automatic check arrives in the step where it first has something to check.

## Steps

| Step | What we add | What you learn |
|---|---|---|
| 1.1 | Repository skeleton: Maven wrapper, parent file, and build checks for formatting, versions and swallowed exceptions | How a multi-module Java build works, and why the build should say no |
| 1.2 | An empty service that starts and reports its health | What Spring Boot sets up for you |
| 1.3 | Postgres in a container, and the first migration | Docker basics, Flyway, why Hibernate must not create tables |
| 1.4 | Get one product, with a `Money` type, the first integration test and the architecture tests | Controller, service, repository, Testcontainers, ArchUnit |
| 1.5 | One error format | Problem details, and what must not leak to clients |
| 1.6 | List products by page and category | Paging, indexes, the N+1 query problem |
| 1.7 | Create, update and archive | Validation, transactions, unit tests, and a test where two people edit at once |
| 1.8 | API documentation | OpenAPI generated from code |
| 1.9 | A container image for the service | Image layers, small images, not running as root |
| 1.10 | Docker Compose for service and database, and one script that calls every endpoint | Start everything with one command, health checks, startup order, proof from a running system |
| 1.11 | GitHub Actions pipeline | Build, test, secret scan and container user check on every push |

After 1.11 we write the interview questions for this phase.

## Not in this phase

Login, caching, Kafka, product images, text search and stock levels.

## Done when

- A clean checkout starts with one command and passes all tests with one command.
- Wrong input, a missing product, a duplicate SKU and a conflicting edit each return the right status in the same error format.
- The endpoint script passes against the running containers.
- Every check is proven to work: we break the rule once on purpose and watch it fail.
- The pipeline is green on GitHub.
- You can draw the path of a request from memory.

## Needed on your machine

| Tool | State on 15 December 2026 |
|---|---|
| JDK 25 | Installed. `JAVA_HOME` still points to Java 26 |
| Docker Desktop | Installed |
| Maven | Installed. The project will bring its own pinned version |
| Git email | Personal address set for this repository only |
