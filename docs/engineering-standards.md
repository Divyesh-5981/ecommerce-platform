# Engineering standards

A rule that nobody checks is a wish. We prefer, in this order:

1. Design the code so the mistake cannot be written.
2. Fail the build, with a message that says how to fix it.
3. Catch it in a test.
4. Leave it to review, only when a machine cannot judge it.

When the same correction comes up twice, it moves up this list.

## Rules a machine checks

| Rule | How it is checked | From step |
|---|---|---|
| Formatting is never discussed | Spotless fails the build | 1.1 |
| Services do not set their own library versions. Shared versions live in the parent file | Build check | 1.1 |
| No empty `catch` blocks, and a new exception keeps the original cause | PMD fails the build | 1.1 |
| A check that crashes counts as a failure | PMD fails the build | 1.1 |
| Database changes only through migrations, and an applied migration is never edited | Flyway, at startup | 1.3 |
| Database tests use real Postgres, never an in-memory stand-in | Testcontainers | 1.4 |
| Controllers never touch the database directly | ArchUnit test | 1.4 |
| Controllers never use database entities, so entities cannot leak out as JSON | ArchUnit test | 1.4 |
| Features do not reach into each other's internals | Package-private classes, and an ArchUnit test | 1.4 |
| No `Thread.sleep` in application code or tests | ArchUnit test | 1.4 |
| Every error uses the same format | Integration tests | 1.5 |
| An endpoint is closed until a rule opens it, also for admins | `AccessIT` | 3.2 |
| Losing the cache never breaks a request | `ProductCacheOutageIT` | 2.3 |
| An event never leaves without its data, and no data without its event | `Outbox` refuses to work outside a transaction, `MessagingIT` | 4.5 |
| Messages about one thing never overtake each other | `OutboxSenderIT` | 4.5 |
| Unknown is never treated as a failed payment | `NoClearAnswerIT` | 5.3 |
| An order only moves along the planned states | `OrderSagaIT` | 5.4 |
| One order stays one trace, also over the outbox and the payment job | `MessagingIT`, `TakePaymentIT`, `scripts/check-monitoring.sh` | 6.2 |
| A stranger cannot choose our trace ids | `GatewayIT` | 6.2 |
| Metrics cannot be read on the public port | `HealthIT`, `GatewayIT` | 6.1 |
| Every alert fires when it should, and only then | `scripts/test-alerts.sh` in the pipeline | 6.4 |
| One greedy customer cannot take the shop from the others | `RequestLimitIT`, `GreedyCustomerJourney` | 7.1 |
| Losing the limits never stops a customer, also at the start | `RequestLimitOutageIT`, `RequestLimitFrozenStartIT` | 7.1 |
| A change to what services say to each other is always visible in a review | Contract tests, `scripts/check-contracts.sh` | 7.2 |
| No image has a serious weakness that is already fixed | `scripts/scan-images.sh` in the pipeline | 7.4 |
| Containers do not run as root | The pipeline inspects the built image | 1.11 |
| No secrets in git | `.env` is ignored, and the pipeline scans for secrets | 1.11 |

## Rules that need judgment

| Rule | What we look for |
|---|---|
| Fix the cause, not the symptom | A bug fix starts with a test that fails. No retry is added without saying which failure it is for |
| A failure is never hidden behind a default value | No tool can judge whether returning `0` or an empty list is right, so we test it |
| A check has failed at least once | We break the thing that it protects, and look whether it notices |
| A bad pattern is removed everywhere | When we replace a pattern, no old copies stay behind to be copied again |
| We add a tool only for a problem we can name | A decision record |
| Comments explain why | If a comment gives an order, such as "never call this", it becomes a check instead |
| Claims in documents have a source or a test | A link, a date, or the name of the test |
| An alert needs an action, and a metric has no ids as labels | Each alert has a `first_step`. Labels have few values |
| Shortcuts are marked `LEARNING SHORTCUT` | We search for them before each phase ends |

## Test the failures that cost money

| Failure | Where |
|---|---|
| Two people edit the same record | Catalog, Phase 1 |
| Another service is slow or down | Cart, Phase 2 |
| The same event arrives twice | Order and Inventory, Phase 4 |
| Two buyers want the last item | Inventory, Phase 4 |
| A service crashes between saving and publishing | Order, Phase 4 |
| Payment fails after stock was reserved | Saga, Phase 5 |

We draw the states and their transitions before we code a flow like this.

## What we deliberately leave out

| Idea | Why not now |
|---|---|
| Hexagonal architecture everywhere | Extra layers with little gain in a small CRUD service. We look again for Order, which has real business rules |
| A service registry such as Eureka | Docker Compose and Kubernetes already find services by name |
| A config server | Environment variables are enough for seven programs |
| Virtual threads by default | Off in Spring Boot unless enabled. We measure first, because the database connection pool is often the real limit |
| A coverage percentage target | It rewards easy tests. We cover the rules and failures that matter |
| Formal proof tools such as TLA+ | Too much for our size. The failure tests above give more value |
| Automatic merging | Every change is reviewed, because the owner must be able to explain it |

## A step is done when

1. It builds and all tests pass from a clean checkout.
2. The failure cases are tested, not only the happy path.
3. There is proof: the test results, and a real request and response once the service has an endpoint.
4. The learning note is written.
5. You can explain it and have answered the three questions.
6. It is committed in small steps. Nothing is pushed without your yes.

Several of these ideas come from [a talk by Lauren Tan](https://ai.engineer/talks/O_zcc6Xl12g-all-code-is-slop-except-mine) on keeping quality high when agents write code.
