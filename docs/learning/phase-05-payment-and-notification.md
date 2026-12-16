# Phase 5: what we built and why

The [design](../architecture/payment-and-notification.md) has the diagrams, the topics and the rules.

## Words you need first

| Word | Meaning |
|---|---|
| Saga | A chain of small steps across services. Each step that can be undone has an undo |
| Compensation | The undo of a step, such as giving stock back |
| Point of no return | The step after which nothing may fail any more. Ours is the payment |
| Payment provider | A company such as Stripe that charges the card for us |
| Claim | A note on a row: "I am working on this until 10:32" |
| Head of line blocking | One slow customer at the counter, and everyone behind has to wait |
| Orchestration | One service leads and tells the others what to do |
| Choreography | Nobody leads. Each service reacts to what it hears |

## 5.1 Services we do not own

- **What:** WireMock plays the payment provider, and Mailpit plays the mail server. Both are real programs on the network.
- **Why not a fake class in the code?** Then timeouts, headers and broken answers would never be tested. Those are the hard part.
- **Best practice in production?** Yes for tests. Before going live you also run against the provider's own test mode, because a stand-in only knows what we believe about the provider.
- **Common mistake:** letting test payments run in the same setup as real ones.
- **Interview angle:** "How do you test against a third party?"

## 5.2 Giving stock back

- **What:** Order sends `ReleaseStock`, and Inventory gives back what the order held.
- **How it works:** Inventory looks up its own reservations of the order. The message does not say how much. So a wrong message cannot give back too much.
- **Safe to repeat:** after the first time there is nothing left to give back, and the answer is the same.
- **Common mistake:** adding the quantity from the message to the stock. A repeated message then creates stock out of thin air.
- **Interview angle:** "What makes a good undo step?"

## 5.3 Charging once

You post a letter with cash and never hear back. Did it arrive? Sending the same cash again may pay twice. But a letter that says "this is payment number 17" can be sent ten times. The other side takes it once.

| Wrong way | Right way |
|---|---|
| A timeout means the payment failed | A timeout means we don't know |
| A new key for every try | The same key for every try, saved before the first one |
| Try again forever | Stop after 20 hours, because the provider forgets keys after 24 |
| Charge inside the Kafka listener | Save in the listener, charge in a job |

- **Claiming:** the job sets "try again in 30 seconds" and saves that before it calls the provider. If our copy crashes, the 30 seconds run out and another copy continues. Nobody has to clean up.
- **`SKIP LOCKED`:** two copies looking for work do not wait for each other. Each one skips the rows the other holds.
- **Virtual threads:** each payment runs on its own thread, up to 20 at once. These threads mostly wait for the network, and a waiting virtual thread costs almost nothing.
- **Amounts:** providers want whole numbers in the smallest unit. 49 dollars is 4900, but 4900 yen is 4900. Multiplying by 100 everywhere would charge a Japanese customer 100 times too much.
- **Interview angle:** "The payment request timed out. What now?"

## 5.4 The whole saga

- **What:** Order now knows every state, from `PENDING` to `CONFIRMED` or `CANCELLED`.
- **Payment comes last,** because it is the step that is hardest to undo.
- **`CANCELLING` is a state of its own.** The payment was refused, but the order still holds stock. Calling it cancelled would be a lie until Inventory has answered.
- **Each change names the state it starts from.** A late or wrong answer is refused and set aside, and the order stays as it is.
- **Card numbers stay out.** The payment method must start with `pm_`. A card number is refused before we store anything.
- **Common mistake:** a set of `if` statements that only check where the order goes, not where it comes from.
- **Interview angle:** "How do you keep data consistent across services?"

## 5.5 An inbox without a database

- **What:** Cart listens to `order.events` and takes out what was bought.
- **Why subtract and not clear?** The customer may have put something new in the cart during those few seconds.
- **The problem:** subtracting twice is wrong, and Cart has no Postgres for an inbox table.
- **How it works:** a Lua script in Redis remembers the order id and subtracts. Redis runs one script at a time, so nothing comes in between.
- **Best practice in production?** Yes, on one Redis server. In a Redis cluster, both keys would have to live on the same node, so their names would need a common part.
- **Interview angle:** "How do you make a step idempotent that is not?"

## 5.6 One email per result

- **What:** a service that only listens, and sends an email when an order is decided.
- **It can happen twice:** we send, crash, and have not saved that we sent. The mail server cannot recognise the repeat. We choose "maybe twice" over "maybe never".
- **Timeouts are not set by default.** Java's mail library waits forever for a mail server that does not answer. We set 2 and 3 seconds.
- **Two kinds of failure:** if the server is away, we wait. If it refuses one address, that email is set aside and the next one goes out.
- **Interview angle:** "Can a user get the same email twice?"

## 5.7 Breaking it on purpose

A script plays 24 customers who order nonstop. Some cards are refused, and one product has only 300 pieces. Afterwards it compares five places: the orders, the stock, our payments, the provider's own list of requests, and the mailbox.

| What we broke | Orders | Result |
|---|---|---|
| Nothing | 10,790 | Everything matches |
| The provider freezes for 7 s, three times | 24,209 | Everything matches. 629 payments needed more than one try |
| Order, Payment, Inventory, Kafka, Cart, Notification and Postgres killed in turn, while the provider or the mailbox is frozen | 26,216 | Everything matches. 592 payments needed more than one try |
| The same again, after the fixes below | 22,362 | Everything matches. 547 payments needed more than one try |

"Everything matches" means:

- Every accepted order exists once and is decided.
- Confirmed orders, paid payments and charges at the provider are the same number, with the same amounts.
- Stock is held only for confirmed orders. The scarce product is never sold too often.
- Every customer got the right email. No message is in a dead letter topic.

In the third storm the provider saw 91 requests again that it already knew. Without the fixed key, some of those customers would have paid twice.

We also removed 25 protections from the code, one at a time. The tests noticed 22. Two of the others were real gaps and have tests now: a second answer for the same payment, and payments that wait for each other. The third changes nothing, because the database refuses negative amounts too.

## What went wrong, and what it taught us

- **A wait of 5 ms that cost half the speed.** The queue of unsent messages grew to over 20,000. Since version 4, Kafka's client waits 5 ms before it sends, hoping for more messages to bundle. That is good for many messages at once. We send one at a time, so we only waited. Set to 0, we saw about 50 waiting messages after the storm, and about 110 orders per second are decided instead of 55.
- **500 instead of 503 when a service dies while it answers.** The headers were already there, the rest never came. The gateway only knew failed connections.
- **An error with the wrong length.** Found by the test for the bug above. The gateway kept the header "500 bytes follow" from the dead service and sent a short error. The client waits for the rest, which never comes.
- **A test that passed before the fix.** The first test for this bug was green without any change, so it tested something else. Always see a test fail first.
- **Message contents in the log.** When a send fails, Spring logs the first 100 characters of the message. Ours can hold an email address. Now only the topic and the error are logged.

## Known limits

- Order the same product twice within seconds, emptying the cart in between, and the second cart loses it. [Details](../architecture/payment-and-notification.md#cart-after-the-purchase).
- `NEEDS_REVIEW` only writes an error to the log. Since Phase 6, it is also an alert.
- There is no refund and no way to cancel an order yourself.
- The email address stays in Kafka for seven days.
- The provider and the mailbox are stand-ins. Real ones behave in ways we have not seen.
