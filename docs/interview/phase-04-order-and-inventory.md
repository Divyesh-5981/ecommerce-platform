# Phase 4 interview questions: Order and Inventory

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. You save an order and publish an event. What can go wrong?

**Key points:** dual write, crash in between, outbox, at least once.

**Say it like this:** "The database and Kafka cannot share a transaction. If I save first and crash, the event is lost and the order hangs. If I publish first and crash, stock is reserved for an order that does not exist. So I save the event as a row in the same transaction as the order, and a small job sends it later. That is the outbox pattern. The job can crash after sending, so a message can arrive twice, and the receiver has to handle that. I tested it by killing the services under load: 52 thousand orders, none lost."

**Weak answer:** "I put the Kafka call inside the transactional method." The transaction does not cover Kafka. If the commit fails, the event is already out.

## 2. The same message arrives twice. What happens?

**Key points:** at least once, message id, same transaction, not "exactly once".

**Say it like this:** "Every message has an id. The receiver inserts the id into an inbox table in the same transaction as its work. If the id is already there, it skips the message. Both must be in one transaction. If I saved the id first and then crashed, the retry would be skipped and the work would never happen."

**Weak answer:** "Kafka has exactly once, so it cannot happen." That covers reading from Kafka and writing back to Kafka. It does not cover my database.

## 3. Two customers want the last item. How do you make sure only one gets it?

**Key points:** row lock, why not optimistic, fixed order, database check.

**Say it like this:** "I lock the stock row, check, and then reserve. The second customer waits a few milliseconds and then sees zero. I chose a pessimistic lock because many people want the same row at once. With a version number, most of them would fail and retry. In Catalog I did use a version number, because two admins rarely edit the same product. If an order has several products, I always lock them in the same order, or two orders can block each other. And a check in the database refuses to reserve more than we have, in case my code is wrong."

**Weak answer:** "I use synchronized." That works inside one copy of the service. We run several.

## 4. A customer clicks Buy twice. How many orders are there?

**Key points:** idempotency key, unique constraint, race, same answer again.

**Say it like this:** "One. The app sends an idempotency key, and the database has a unique constraint on customer and key. Looking for the key first is not enough, because two requests can look at the same moment. So I also catch the constraint error and return the first order. If the same key comes with a different total, I answer 409, because that is a bug in the client."

**Weak answer:** "The button is disabled after the first click." The network can also repeat a request, and not every client is our website.

## 5. Kafka is down for ten minutes. What does the customer notice?

**Key points:** still accepts orders, 202, pending, catches up.

**Say it like this:** "They can still order. The order is saved with its message in the outbox, and the answer is 202 with the status pending. When Kafka is back, the outbox is sent and the orders are decided. I tested this, and also the harder case where the services start while Kafka is down. That is why Kafka is not part of the readiness check. If it were, all copies would be taken out of service for a problem they can live with."

**Weak answer:** "Orders fail with an error." Then the message queue has made the system more fragile, not less.

## 6. One message always makes your consumer fail. What now?

**Key points:** it blocks its partition, limited retries, dead letter topic, but not during an outage.

**Say it like this:** "If I retry forever, everything behind it waits. So after three more tries it moves to a dead letter topic, and the rest goes on. But if my own database is down, every message fails. Then I must keep trying, or I would move thousands of good messages aside in a minute. So the error handler asks first: is this message the problem, or am I?"

**Weak answer:** "I log the error and continue." Then the order is lost, and nobody knows.

## 7. Why 202 and not 201?

**Key points:** accepted but not decided, where to look, honesty of the API.

**Say it like this:** "The order exists, but Inventory has not decided yet. 202 tells the client that the work goes on. The answer has the address of the order, and the client looks there. If I waited for Inventory, I would be back to a synchronous call, with all its failures."

**Weak answer:** "Because 202 is for async." True, but the interviewer wants to know what the client does next.

## 8. Your services recover from a crash, but only after 45 seconds. Why?

**Key points:** consumer group, session timeout, trade-off.

**Say it like this:** "I saw almost this. Each partition belongs to one copy of the service. If a copy crashes, Kafka waits for the session timeout before it gives the partition to another. The default is 45 seconds. I set 15. If it is too short, a copy that pauses for garbage collection loses its partitions for no reason. With a clean shutdown the copy leaves the group, and nobody waits."

**Weak answer:** "Kafka is slow." Find the number in the configuration first.

## Trade-off questions

| Question | Short answer |
|---|---|
| Outbox with a job, or Debezium? | The job needs nothing new to run and is easy to test. Debezium is faster and does not ask the database all the time, but it is one more system to run. I would switch when one sender is too slow |
| Orchestration or choreography? | Order leads, so one place shows where an order is. With choreography the services know less about each other, but nobody sees the whole flow |
| Why is the order id the key? | Messages about one order stay in order, and different orders can run in parallel. With the product id as key, an order with three products has no clear place |
| Why not one database for Order and Inventory? | Then one transaction would do, and this phase would be ten lines. It is the right choice for a small shop. With separate services, each team can change and scale its part, and this is the price |
| Reserve on "add to cart" or on order? | On order. Most carts are never bought, and they would block stock for people who want to pay |
