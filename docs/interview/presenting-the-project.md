# Presenting the project

## Resume

Use three or four of these, not all. Pick the ones that match the job ad.

**E-commerce platform (personal project)**, Java 25, Spring Boot 4, Kafka, PostgreSQL, Redis, Keycloak, Docker, Kubernetes

- Designed a shop backend with seven Spring Boot services and built it with an AI coding agent, under my own engineering rules and 342 automated tests
- Kept orders, stock and payments consistent across separate databases with a saga, an outbox and idempotent consumers. 29,512 test orders matched in all systems while services, Kafka and Postgres were killed in turn
- Prevented overselling under load: more than 5,800 orders competed for 300 items while services crashed, and never more than 300 were sold
- Replaced all seven services in a local Kubernetes cluster with no failed request in about 22,000
- Traced a rare timeout (1 in 685,000 requests) to a single lost network packet, and fixed it
- Built a GitHub Actions pipeline with contract tests, image scans, end-to-end tests and a Kubernetes cluster. It takes about 19 minutes
- Made each order traceable through all services with Prometheus, Loki, Tempo and Grafana, with nine tested alerts

### Before you send it

| Line | You must be able to |
|---|---|
| Saga, outbox, idempotent | Draw the order flow on paper, and say what happens if each step crashes |
| Overselling | Explain how a locked row decides who gets the last item, and why two orders can't wait for each other forever |
| No failed request | Explain the 5 seconds pause before a copy stops |
| Lost packet | Say why 0.5 seconds is too short and 1.5 is enough |
| Pipeline | Say what each check found that the others could not |

If you can't do it yet, leave the line out. One wrong answer about your own resume costs more than a missing line.

**Do not write:** "production", "thousands of users", "AWS", or "expert in". All numbers come from tests on one laptop, so say that when someone asks. And first [make them yours](#make-the-stories-yours).

## Two minutes

For the first call, or when somebody says "tell me about a project". Say it in your own words. The order matters, not the sentences.

> I'm a frontend engineer with almost four years of React and Next.js, and I'm moving into Java backend. To learn it properly, I built the backend of an online shop. A customer logs in, fills a cart, orders and pays. Payment is a stand-in, so no real money moves.
>
> It has seven Spring Boot services. Each one has its own data. They talk over REST when they need an answer now, and over Kafka when something has happened.
>
> The interesting part is what happens when things break. Think of an order: the stock is in one database, the payment in another. If the payment is refused, the stock must go back. No single transaction covers that. So the order service leads the process step by step, and each step can be undone. That is called a saga.
>
> I wanted proof that it works. So I ran a test where 24 customers order nonstop, while services, Kafka and the database are killed one after the other. Afterwards I compared the orders, the stock, the payments and the emails. Almost 30,000 orders, and everything matched.
>
> I used an AI coding agent for most of the code. My part was to decide what to build, to set the rules, and to understand each piece, because I have to explain it to you.
>
> I can tell you more about the order flow, the failure tests or Kubernetes. What interests you most?

**Why this works:** it says who you are, gives one problem and one proof, and ends with a choice. The interviewer now asks about something you know well.

## Five minutes

For a technical interview. Share the [system picture](../architecture/overview.md) or draw it while you talk.

| Minute | Part | Picture to draw |
|---|---|---|
| 0 to 0:45 | What it is, and why microservices | Gateway, six boxes, Kafka |
| 0:45 to 2 | One order from start to end | Order, Inventory, Payment in a row |
| 2 to 3:15 | What happens if it breaks, and the proof | A cross on one box |
| 3:15 to 4:15 | A problem you had to find | Two machines and a lost arrow |
| 4:15 to 5 | What you would do differently | Nothing |

> **What it is.** This is the backend of an online shop: one gateway and six services for catalog, cart, order, inventory, payment and notification. Login is done by Keycloak. To be honest, a real shop of this size should be one program with clear parts inside. It would be cheaper and easier to run. I chose microservices because I wanted to learn what happens when the parts are separated.
>
> **One order.** The customer clicks "buy". Order asks Cart what is in it and Catalog for the real price, because I never trust a price from the browser. It saves the order as pending and answers at once. In the same database transaction, it writes a message into a table. That table is called an outbox. A small job sends the messages to Kafka. So there is never a saved order without a message, or a message without an order.
>
> Inventory reads the message and locks the row of that product. Then it looks: is enough left? If yes, it reserves the items. A second customer who wants the same product waits for some milliseconds, and then sees the new number. So two people can never get the last lamp. Then Payment charges the card, and at the end the customer gets an email. If the card is refused, Order tells Inventory to give the stock back.
>
> **When it breaks.** Kafka can deliver a message twice, so each service remembers which ones it has handled. The hardest case is the payment. We ask the provider to charge the card, and the connection breaks. Did it take the money? We can't know. So we ask again with the same key, and the provider recognises it.
>
> I didn't want to just believe that, so there is a test I call the storm. For two minutes, 24 customers order nonstop, and every eleven seconds something is killed: a service, Kafka, or the database. Then it compares the orders, the stock, the payments and the emails. Last time it was almost 30,000 orders, and everything matched. 44 times, the provider was asked for money it had already taken. Then I broke the key on purpose, to see if the test notices. It did. It found 283 charges too many.
>
> **A problem I had to find.** The shop also runs in a small Kubernetes cluster on my laptop. There, one request in 685,000 failed. It took 0.52 seconds, and our timeout was 0.5. I looked at what happened half a second earlier, and the network had lost one packet at exactly that moment. The system sends a lost first packet again after one second, but we had already given up. I dropped packets on purpose to prove it: 99 lost packets, 99 errors. With a timeout of one and a half seconds, it was 7 errors for 98 lost packets.
>
> **What I would do differently.** I would start with one program, and separate a service only when there is a reason, for example a part that needs far more machines than the rest. And some things are missing for real use: backups, encryption between the services, refunds, and a real cloud. I know those gaps and can tell you how I would close them. Where would you like to go deeper?

**If you have less time,** leave out the second story. Never leave out "what I would do differently". It shows judgment.

## Make the stories yours

An AI agent ran most of these experiments first. If you say "I tested it", you must have done it. Most take less than half an hour, and afterwards the sentence is true. Write down **your** numbers, and use those.

| Story | Do this | What you should see |
|---|---|---|
| Nothing gets lost | `./scripts/storm.sh` | The counts at the end, and a green test |
| The key stops a second charge | In `PaymentJob`, send a new random key for each second try. Rebuild Payment, run the storm | Red: "nobody paid twice". Then undo it |
| Nobody is sold too much | Remove `@Lock` from `StockRepository` and run `ReservationRaceIT` | Red. Then undo it, and say why |
| Payment is down | `docker compose stop payment-service`, place an order, look at it, start Payment again | The order waits, then it is confirmed |
| New version without a lost request | Start [Kubernetes](../../README.md#run-it-in-kubernetes) and run `./scripts/check-no-gap.sh` | About 1,000 requests, all answered |
| Why the pause matters | Remove `preStop` from `java-service.yaml`, deploy, run it again | Some errors, if you are lucky. At 20 requests a second you may need several tries |
| The lost packet | The commands below, in the same cluster | Errors with a timeout of 500 ms, far fewer with 1500 ms |

For the last one, both machines of the cluster lose each twentieth first packet to Catalog while you send requests. The timeout is the first `connect-timeout` in the [gateway settings](../../services/api-gateway/src/main/resources/application.yaml).

```
RULE="FORWARD -p tcp --syn --dport 8081 -m statistic --mode nth --every 20 --packet 0 -j DROP"
for machine in shop-worker shop-worker2; do docker exec $machine sh -c "iptables -I $RULE"; done
curl -s --rate 20/s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:8000/api/v1/products?x=[1-1000]" | sort | uniq -c
for machine in shop-worker shop-worker2; do docker exec $machine sh -c "iptables -D $RULE"; done
```

## How to practise

Reading is not enough. You must hear yourself say it.

1. **Draw first.** Draw the order flow without looking. Compare it with the [checkout flow](../architecture/checkout-flow.md). Repeat until it is right three times in a row.
2. **Speak the 2 minutes aloud** and record yourself. Use your own words. If it sounds read out, change the words.
3. **One phase a day.** Read the questions in this folder, close the file, and answer aloud. Then compare the key points.
4. **Break it yourself.** Start with the table above, and watch your order in Grafana while Payment is down. A thing you saw is easier to tell than a thing you read.
5. **Write one feature without AI.** This matters most. "Cancel an order" is a good one: it is missing, and it touches the order status, the stock and the messages. Then you know the code from the inside, and you have a story that is fully yours.

| If you have | Start with |
|---|---|
| One evening | The 2 minutes, the order flow, and [Order and Inventory](phase-04-order-and-inventory.md) |
| One week | One phase a day, then [Gaps and weaknesses](gaps-and-weaknesses.md) |
| Two weeks | The same, and the feature from point 5 |
