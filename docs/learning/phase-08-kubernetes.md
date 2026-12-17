# Phase 8: what we built and why

The design has the diagrams: [Kubernetes](../architecture/kubernetes.md).

## Words you need first

| Word | Meaning |
|---|---|
| Cluster | Several machines that work as one |
| Node | One machine in the cluster. Ours are Docker containers that play machines |
| Pod | One running copy of a program |
| Deployment | The order "keep two copies of this", and how to replace them |
| Service | One fixed name for all copies. Requests go to one of the ready ones |
| Probe | A question that Kubernetes asks each copy again and again, such as "are you ready?" |
| Rolling update | Replace the copies one by one, so that some always work |
| Drain | Empty a machine on purpose, for example to update it |
| Kustomize | Puts YAML files together and changes a few values for each place |

## 8.1 and 8.2 The shop in a cluster

Compose is a list of orders: start this, then that. Kubernetes is a manager with a wish list. It walks through the shop all day and fixes whatever does not match the list.

- **What:** seven services in the namespace `shop`, with two copies of the four that customers wait for. Postgres, Kafka, Redis and Keycloak are in `shop-backing`.
- **Why two namespaces?** On AWS the second one goes away, because those become managed services. The first one stays as it is.
- **There is no start order.** At the first start, our services ran before Postgres was even downloaded. They stopped, and Kubernetes started them again, five times. Then all was fine. In Compose we used `depends_on`. In a cluster that helps nobody, because Postgres can also go away on a Tuesday afternoon.
- **Each image gets its own id as its version.** With the version `latest`, Kubernetes cannot see that something is new, and you cannot go back.

| Wrong way | Right way |
|---|---|
| "Alive" checks the database | "Alive" checks only the program. "Ready" checks the database |
| Restart after three missed answers | Six, with 10 seconds between them. Java can pause for a moment |
| Set a processor limit | Reserve a little and set no limit. Java needs a lot at the start |
| One secret with all passwords for everyone | Each service gets only its own |

- **Best practice in production?** The services, yes. The databases, no: they have one copy and no backup. Use managed ones, or an operator.
- **Good to know:** a Kubernetes Secret is not encrypted. It is only written in another alphabet. In production, the real passwords come from a place such as AWS Secrets Manager.
- **Interview angle:** "What is the difference between liveness and readiness?"

## 8.3 Who may call whom

Without rules, every copy in a cluster can reach every other one. If an attacker gets into Notification, they can talk to Payment.

- **How it works:** one rule closes everything. Then each way that the shop needs gets its own rule, such as Order to Cart.
- **A forgotten rule causes no error.** Everything works, only too much of it. So a script tries ten connections that must fail, for example from Order to the internet.
- **We tested the script too.** Without the rules it must complain ten times. It complained nine times. The tenth try failed for another reason, so it had proved nothing. Now it is correct.
- **Interview angle:** "How do you limit the damage if one service is hacked?"

## 8.4 A new version while customers buy

Think of changing the staff in a shop. The new person comes first. Then the old one stops taking new customers, finishes with the last one, and goes home.

Each service got new copies while requests arrived:

| | Requests | Failed |
|---|---|---|
| All seven services, twice, with 48 orders | about 22,000 | 0, and all 48 orders were confirmed |
| The same four services, but without the 5 seconds pause, and with more requests | about 15,000 | More than 100: broken connections, timeouts and 503 |

- **Why the pause?** "Stop" and "send it no more requests" happen at the same time. The second needs a moment to reach all machines.
- **More copies under load:** we sent 685,000 requests. Catalog grew from two to four copies in about 30 seconds.
- **The limit for scaling is a fixed amount,** half a processor. The usual way is a share of what is reserved, such as 70%. We reserve only a tenth, so each normal start would look like a rush.
- **Interview angle:** "How do you deploy without downtime?"

## 8.5 Breaking it on purpose

The [table with all results](../architecture/kubernetes.md#when-something-breaks) is in the design. Three of the tests found real mistakes of ours.

## What we found on the way

- **One request in 685,000 failed, and it was our fault.** It took 0.52 seconds. The network had lost the first packet of a connection. TCP sends it again after one second, but our gateway gave up after half a second. So each lost packet became an error. We dropped packets on purpose: with 0.5 seconds, 99 lost packets made 99 errors. With 1.5 seconds, 98 made 7, and those lost the second packet too. Cart and Order never had the problem, because they repeat a failed call once.
- **A lost machine took six minutes to repair.** The default is made for programs with data. Now it takes about 95 seconds.
- **After that, a new copy could not start: "no more connections".** Postgres still counted the connections of the dead machine. And more copies always mean more connections. Scaling one part moves the problem to the next part.
- **A setting was silently replaced.** Our common file had a list of settings, and each service had its own list. Kustomize does not join such lists. Order would have started without its password. We saw it because we read the result before we used it.
- **The copies do not move back.** After an emptied machine returns, everything still runs on the other one. The next new version spreads the copies again.
- **Two false alarms were our own test tools.** Once the laptop had no free ports left. Once an older test was still running, and the request limit correctly refused the sum of both.

## Known limits

- Both workers run on the same computer. That is good for practice, but it protects from nothing.
- If a machine dies, about half of the requests hang until Kubernetes notices it, after 50 seconds.
- On our cluster, some new connections still go to the dead machine for two more minutes. The network remembers old connections, and Docker makes all customers look like one, so their port numbers repeat.
- Payment, Inventory and Notification have one copy. If it dies, orders wait for a few seconds and then go on. Only the stock page of the admin has a gap.
- The new version and the old one share the database for a moment. Nothing checks yet that a database change fits both.
- Keycloak loses its keys when it restarts, so everyone must log in again. It needs a database in production.
