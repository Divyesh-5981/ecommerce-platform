# Phase 5 interview questions: Payment, the saga and Notification

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. You charge a card and the request times out. What do you do?

**Key points:** unknown is not failed, same idempotency key, only a clear no counts.

**Say it like this:** "I don't know if the money was taken, so I must not guess. If I cancel, the customer may have paid for nothing. If I simply send it again, they may pay twice. So I send the same request with the same idempotency key. The provider recognises the key and gives me the first answer. The key is the id of my payment row, and I save that row before the first try. Only a clear refusal counts as a no. A 500, a timeout or a 401 means: ask again later."

**Weak answer:** "I retry three times and then mark it as failed." After three timeouts you still don't know. You may be cancelling a paid order.

## 2. How long can you safely retry?

**Key points:** keys expire, stop before that, a person decides.

**Say it like this:** "Not forever. Stripe, for example, may forget a key after 24 hours. After that, the same request is a new charge. So I stop after 20 hours, mark the payment as 'needs review' and log an error. A person compares it with the provider's records. This should almost never happen, but it is about money, so I don't want the code to guess."

**Weak answer:** "Until it works." One long outage, and your own retry charges people twice.

## 3. Order, Inventory and Payment each have their own database. How do you keep them consistent?

**Key points:** saga, undo steps, orchestration, not immediately consistent.

**Say it like this:** "With a saga: a chain of local transactions where each step has an undo. Order leads it. It asks Inventory to reserve, then asks Payment to charge, then confirms. If the payment is refused, Order asks Inventory to release the stock and waits for the answer before it calls the order cancelled. Each step is safe against crashes because of the outbox and the inbox. The price is that for a short time the services disagree, and the order has a status that says so."

**Weak answer:** "A distributed transaction with two-phase commit." All databases would hold locks and wait for each other, and Kafka and the card provider cannot take part.

## 4. Why do you reserve stock first and charge second?

**Key points:** hard-to-undo step last, no refunds, point of no return.

**Say it like this:** "Because releasing stock is free and a refund is not. A refund takes days and annoys the customer. So I put the step that is hard to undo at the end. Once the payment succeeds, nothing after it can fail, so I never need a refund to repair my own process. The cost is that stock is held while we wait for the payment."

**Weak answer:** "It does not matter, because I can undo every step." You can, but not at the same price.

## 5. Why does the Kafka listener not call the payment provider directly?

**Key points:** head-of-line blocking, database connection, claim that runs out, `SKIP LOCKED`.

**Say it like this:** "One payment without an answer would block every payment behind it in the same partition. And I would hold a database connection during a slow call to another company. So the listener only saves the payment. A job claims waiting payments for 30 seconds, calls the provider without an open transaction, and saves the result. If the copy crashes, the claim runs out and another copy takes over. `SELECT FOR UPDATE SKIP LOCKED` lets several copies claim at the same time without waiting for each other."

**Weak answer:** "For performance." Partly true, but the main reason is that one bad payment must not stop the others.

## 6. Can a customer get the same email twice?

**Key points:** yes, rarely. Cannot be avoided, choose which error.

**Say it like this:** "Yes, if we crash in the moment after sending and before saving. The mail server does not know an idempotency key, so I have to choose: maybe twice, or maybe never. For an order confirmation, twice is better. For payments I don't have to choose, because the provider recognises repeats."

**Weak answer:** "No, I have an inbox table." The inbox and the mail server do not share a transaction.

## 7. How does the cart get emptied, and what if that message comes twice?

**Key points:** event, subtract instead of clear, not idempotent by itself, Lua script.

**Say it like this:** "Order announces that it is confirmed, and Cart listens. Cart subtracts what was bought instead of clearing everything, because the customer may have added something since. But subtracting twice is wrong. Cart has only Redis, so a Lua script remembers the order id and subtracts in one step. Redis runs a script without interruption, so both happen or none."

**Weak answer:** "Order calls DELETE on the cart." Then Order needs the customer's token long after the request, and a failed call leaves the cart full.

## 8. How do you test a payment provider you don't own?

**Key points:** fake over real HTTP, failure cases, limits of a fake.

**Say it like this:** "With WireMock, which plays the provider over real HTTP. The happy path is the easy part. I test ten kinds of trouble: 500, timeouts, a broken connection, an empty answer and so on. Each time I check that we ask again with the same key. A fake only proves that my code fits my own idea of the provider. Before going live I would also run against the provider's test mode."

**Weak answer:** "I mock the client class with Mockito." Then timeouts, headers and broken answers are never tested.

## Trade-off questions

| Question | Short answer |
|---|---|
| Orchestration or choreography? | Orchestration here: four steps with an undo are easier to follow in one place. For announcements like `order.events` I use choreography, because Order does not need to know who listens |
| Why not authorise first and capture on shipping? | Most shops do that. The bank holds the money, and you take it when the parcel leaves. We have no shipping, so one step is enough for now |
| Why put the email address into the event? | Notification then works without access to all accounts. The cost: personal data stays in Kafka for seven days |
| Why does Cart not have its own Postgres just for an inbox? | A whole database to remember ids is a lot. Redis can do it in one script |
| When would you move the payment job into a library? | When a second service needs it. One user is not enough to know what the general form is |
