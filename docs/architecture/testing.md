# Testing and pipeline

## Which test finds which mistake

| Test | Runs | Finds | Cost |
|---|---|---|---|
| Unit test | One class | A wrong calculation | Milliseconds |
| Integration test (`*IT`) | One service with real Postgres, Kafka and Redis. Other services are fake | A wrong query, a missing rule, a broken retry | Seconds |
| Contract test (`*ContractIT`) | One service, and a file that both sides agreed on | Two services that no longer understand each other | Seconds |
| End-to-end test (`*Journey`) | Everything, as in production | Wrong settings, missing routes, a flow that does not finish | Minutes |

We want many of the cheap ones and few of the expensive ones. An end-to-end test that fails says "something is broken", and then somebody has to search. So we use it only for what no smaller test can see.

## The gap that contract tests close

Order's tests fake Inventory, and Inventory's tests fake Order. Both use JSON that somebody typed by hand. If Order renames `quantity`, all tests of both services stay green, and the shop is broken.

It is worse with messages. A listener ignores every type that it does not know. If Order renamed `ReserveStock`, Inventory would ignore it without an error, and every order would wait forever.

```mermaid
flowchart LR
    I[Inventory's test] -->|writes what Inventory needs| P[(contracts/<br/>inventory-service-order-service.json)]
    P -->|is checked against what Order really sends| O[Order's test]
```

The side that **receives** the data writes the contract, because it knows what it needs. This is called a consumer-driven contract. The sender may add fields freely. It only fails if it breaks something that somebody uses.

## All contracts

| Who needs it | From whom | What |
|---|---|---|
| Cart | Catalog | Names and prices of products |
| Order | Catalog | Names and prices of products |
| Order | Cart | The items in the customer's cart |
| Inventory | Order | `ReserveStock`, `ReleaseStock` |
| Payment | Order | `TakePayment` |
| Order | Inventory | `StockReserved`, `StockRejected`, `StockReleased` |
| Order | Payment | `PaymentSucceeded`, `PaymentRefused` |
| Cart | Order | `OrderConfirmed` |
| Notification | Order | `OrderConfirmed`, `OrderCancelled` |

**Both tests use the real code.** The receiver gets the example from the contract through real HTTP or Kafka and must do its work. The sender starts the real flow, and we check the message that arrives in Kafka.

**The files are in git.** The receiver's test writes them new each time. The pipeline fails if the result differs from what was committed, so a change to a contract is always visible in a review.

**Always run the whole test class.** If you start only one test of a class, Pact writes a contract with only that part.

**Only contract tests see Pact.** They have their own run in Maven. Pact brings an HTTP client that repeats refused requests, and Spring would use it in all other tests too.

The payment provider has no contract test. A company such as Stripe does not run our tests. Its documentation is the contract.

## End-to-end journeys

They run against the system that Compose starts, only through its public addresses. A customer logs in with a password on the real login page.

| Journey | Why no smaller test can see it |
|---|---|
| A customer buys a product | All seven services, login and email together |
| A refused card | The way back through four services |
| Two customers want the last item | The race goes through the gateway, Order and Inventory |
| Payment is down while somebody orders | Only a real stop and start shows that the order waits and then finishes |
| One customer sends too much | Another customer must not notice |

## The storm

`scripts/storm.sh` is the hardest test. 24 customers order nonstop for two minutes, also with refused cards and with a product of which there are only 300 pieces. At the same time, every 11 seconds, one program is killed and a stand-in freezes: Order, Payment, Inventory, Kafka, Cart, Notification, Postgres and the Redis of the carts take turns.

Then it waits until every order is decided and compares five places:

| Must match | Finds |
|---|---|
| Orders that the customers got an answer for, and orders in the database | A lost or a doubled order |
| Confirmed orders and reserved stock | Overselling, or stock that never came back |
| Confirmed orders and successful payments | Goods without money, or money without goods |
| Our payments and the list of the payment provider | A customer who paid twice |
| All orders and the mailbox | A customer who heard nothing, or the wrong thing |

On 17 December 2026, on one laptop: 29,512 orders, and everything matched. 1,356 payments needed more than one try. 44 times, we asked the provider for money that it had already taken, and the key stopped a second charge.

**We checked the storm too.** We changed Payment so that a second try used a new key. The storm turned red and named 283 charges that belong to no payment. The database showed the same 283.

It is not in the pipeline. It takes six minutes, needs other settings for the limits, and loads the machine fully. Run it after a change to messages, payments or stock.

## The smoke test

`scripts/smoke-test.sh` is short. It answers one question in seconds: is this system up and can it sell? We will run it after each deployment in Phase 9.

## The pipeline

```mermaid
flowchart LR
    B[Build and test<br/>contracts unchanged?] --> I[Build images] --> S[Scan images] --> U[Start everything] --> K[Smoke test] --> M[Follow one order] --> E[End-to-end journeys]
    B --> KI[Build images] --> KU[Start it in Kubernetes] --> KE[Same smoke test<br/>and journeys] --> KG[New copies, one machine less:<br/>no failed request?]
    G[Secrets in git?]
```

- **Cheap checks come first.** A formatting mistake fails in seconds, not after ten minutes.
- **The image scan fails for a serious weakness only if a fix exists.** We can act on that one. For the others we can only wait.
- **The scanner reads a file and has no access to Docker.** Access to Docker is access to the whole machine, and in March 2026 a well-known scanner was [changed by attackers](https://github.com/aquasecurity/trivy/security/advisories/GHSA-69fq-xp46-6x23). We also pin ours by digest, because a tag can be moved.
- **The pipeline also runs once a week without a change.** New weaknesses are found in old code.
