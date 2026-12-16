# Phase 4: what we built and why

The [design](../architecture/order-and-inventory.md) has the diagrams, the topics and the endpoints.

## Words you need first

| Word | Meaning |
|---|---|
| Kafka | A server that keeps messages in lists. Services write to a list and others read from it, at their own speed |
| Topic | One such list, for example `inventory.commands` |
| Partition | A part of a topic. Order is kept inside one partition, not across all of them |
| Key | Decides the partition. Same key, same partition, so the order is kept |
| Consumer group | Copies of one service that share the partitions between them |
| Offset | A bookmark: how far a group has read |
| Idempotent | Doing it twice has the same result as doing it once |

Think of Kafka as a post office with numbered trays. A letter about order 42 always lands in the same tray, and one person empties each tray.

## 4.1 Kafka and two more databases

- **What:** one Kafka server in Compose, and a database with its own login for Order and for Inventory.
- **Why Kafka and not a REST call:** an order must not fail because Inventory restarts. With a message, Inventory does the work when it is back.
- **Common mistake:** letting Kafka create topics by itself. Then a typing mistake creates a new, empty topic, and nobody notices. We turned it off.
- **Best practice in production?** Kafka yes, but with three servers, encryption and logins. Ours is marked `LEARNING SHORTCUT`.
- **Interview angle:** "When would you use a message, and when a REST call?"

## 4.2 Two buyers, one last item

| Wrong way | Right way |
|---|---|
| Read "1 left", decide, then write "0 left". Two buyers both read 1 | Lock the row first, then read and write. The second buyer waits, then sees 0 |

- **How it works:** `SELECT ... FOR UPDATE` locks the stock rows until the transaction ends.
- **Why not a version number, as in Catalog?** There, two admins rarely edit the same product, so a conflict is rare and a retry is fine. Here many buyers want the same product at the same time. Most of them would fail and try again, over and over. Waiting in line is faster.
- **Always in the same order:** buyer A locks lamp then chair, buyer B locks chair then lamp. Each holds what the other needs. This is a deadlock. We sort by product id, so it cannot happen. Without the sorting, our test fails.
- **The safety net:** the database itself refuses `reserved > on_hand`.
- **Interview angle:** "How do you stop overselling?"

## 4.3 One class for safe calls

- **What:** the timeout, retry and circuit breaker code from Cart moved to the shared library as `ServiceCalls`.
- **Why now:** Order calls two services. A third and fourth copy would slowly become different.
- **Common mistake:** sharing too early, or sharing business classes. Order and Cart each keep their own `CatalogProduct`.
- **Interview angle:** "When does copied code become a library?"

## 4.4 Placing an order, safe to repeat

The network drops our answer. Did the order go through? The app cannot know, so it must be able to ask again without buying twice.

- **How it works:** the app makes up an `Idempotency-Key` and sends the same one again. A unique rule in the database on customer and key lets one order in. Every repeat gets that first order back.
- **Why not only "look first, then insert"?** Two clicks at the same moment both look and both find nothing. Only the unique rule stops the second one. Our test clicks six times at once.
- **The customer sends the total they saw.** If the price changed, we refuse. Nobody pays a surprise.
- **No database connection waits while we call Cart and Catalog.** We have 10 connections. Ten slow calls would block everyone.
- **In the name of the customer:** we pass the customer's token on to Cart. Catalog does not need it, so it does not get it.
- **Interview angle:** "What happens if a user clicks Buy twice?"

## 4.5 The outbox

| Wrong way | What can happen |
|---|---|
| Save the order, then send the message | Crash in between: the order waits forever |
| Send the message, then save the order | Crash in between: stock reserved for nothing |
| Save both in one transaction, send later | Nothing is lost. A message may be sent twice |

- **How it works:** the message is a row in the table `outbox`. A job reads the rows every 200 ms, sends them one after the other and deletes each sent row. At the first failure it stops, so no message overtakes another.
- **With two copies of the service** only one sends at a time. A lock in Postgres decides which one.
- **Best practice in production?** Yes. Large systems often read the database log with Debezium instead of asking every 200 ms.
- **Interview angle:** "What is the dual write problem?"

## 4.6 Messages that repeat or never work

- **Repeated message:** its id goes into the table `inbox`, in the same transaction as the work. If the id is already there, we do nothing.
- **Broken message:** three more tries, then it moves to a dead letter topic, and the next message gets its turn.
- **Our database is down:** we try again without limit. Every message would fail, so moving them aside would empty the whole topic into the wrong place.
- **Common mistake:** calling this "exactly once". Kafka delivers at least once. Our work has an effect once, because we remember the ids.
- **Interview angle:** "How do you handle duplicate messages?"

## 4.7 Breaking it on purpose

On the running system. "Books balance" means: every accepted order exists once, is decided, and the reserved stock is the same in both databases.

| What we broke | Result |
|---|---|
| Kafka stopped | Orders still accepted, in about 50 ms. They stay `PENDING` and are decided when Kafka is back |
| Both services started without Kafka | They start. Orders are decided 11 s after Kafka is back |
| Inventory killed | Its work continues after 14 s |
| 8 clients nonstop for 2 x 95 s, while Order, Inventory, Kafka and Postgres were killed in turn | 52,599 orders. Books balance. 295 repeated messages ignored |
| Postgres killed 4 times in 65 s | 3,276 orders. Books balance. Customers got 503 |
| Two copies of both services, one of each killed | 3,472 orders for stock of 300. Exactly 300 got it |

No message ended in a dead letter topic. One copy handled about 190 orders per second on a laptop.

We also removed 21 protections from the code, one at a time. Four removals went unnoticed at first. Two were real gaps and have tests now: stopping after a failed send, and only one sender at a time. The other two change nothing a customer could see: the database has the same rule for quantities, and an unreadable message is only tried a few times too often.

## What went wrong, and what it taught us

- **A listener that heard nothing.** It started before its topic existed. Our service now creates the topics first and listens second, and tries again if Kafka is not there yet.
- **41 seconds of silence after a restart.** Kafka waited for the old copy, which had no chance to say goodbye. The default is 45 s. We use 15 s. Shorter is not always better: a copy that only pauses for a moment would lose its work.
- **500 instead of 503 when Postgres died halfway.** The rollback failed too, and that second error hid the first. "The database is down" was also defined in two places, and both missed this case. Now there is one definition.
- **The API docs asked for the customer id.** It comes from the token, so it was never used. The docs no longer show it.

## Known limits

- The cart is not emptied, because the order is not paid yet. Phase 5 does it. Until then, a new key means a second order.
- Reserved stock is never released. This is also Phase 5.
- Nobody was told about a message in a dead letter topic. Since Phase 6, an alert does.
- The sender waits for Kafka after each message. That is simple and keeps the order, but it limits the speed.
- `PUT /stock` accepts any product id. Inventory does not ask Catalog whether the product exists.
