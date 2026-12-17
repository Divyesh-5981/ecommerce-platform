# Kubernetes

Docker Compose starts containers. Kubernetes keeps a promise: "there are always two gateways". If one dies, it starts another, also at night and also on another machine.

You describe what you want, and Kubernetes compares it with what is there, again and again. It is like a thermostat. You set 21 degrees, and you do not tell the heating when to start.

## The parts we use

| Part | What it is | In our shop |
|---|---|---|
| Pod | One running copy of a program | One copy of Order |
| Deployment | "Keep this many copies, and replace them one by one for a new version" | Each of the seven services |
| StatefulSet | The same for a program that owns data. Each copy keeps its name and its disk | Postgres, Kafka, the Redis for carts |
| Service | One stable name and address for all copies | `http://order-service:8084` |
| ConfigMap, Secret | Settings, and settings that are secret | Addresses, and passwords |
| Namespace | A folder with its own rules | `shop` and `shop-backing` |
| NetworkPolicy | Who may call whom | Only the gateway may call Order |

## What runs where

```mermaid
flowchart LR
    Customer -->|localhost:8000| G
    Customer -->|localhost:8180| KC
    subgraph shop [Namespace shop: our seven services]
        G[Gateway x2] --> C[Catalog x2] & Ca[Cart x2] & O[Order x2] & I[Inventory]
        O --> Ca & C
        Ca --> C
        P[Payment]
        N[Notification]
    end
    subgraph backing [Namespace shop-backing: what they need]
        PG[(Postgres)]
        K{{Kafka}}
        R[(Redis x3)]
        KC[Keycloak]
        PP[Payment provider]
        M[Mailbox]
    end
    shop --> backing
```

**Why two namespaces?** Our own services follow the strictest security rules that Kubernetes has. Not every foreign image can. And on AWS, the second namespace disappears: a database becomes a managed service there. Then `shop` stays as it is, and only the addresses change.

**No monitoring here yet.** Prometheus, Loki, Tempo and Grafana need more than 1 GB, and this machine does not have it next to a cluster. They stay in Compose.

## Is this copy healthy?

Kubernetes asks each copy three questions:

| Question | Address | If the answer is no |
|---|---|---|
| Have you started? | `/livez` | Wait, up to two minutes |
| Are you alive? | `/livez` | Start it again |
| Can you take requests? | `/readyz` | Send it no requests, but leave it running |

**"Alive" never looks at the database.** If it did, a database that is down for a minute would restart all services. They would all start at the same time and make it worse.

"Ready" does look at the database, because a service without its database can only give errors. It does not look at Kafka, because orders are still accepted without it.

## A new version without a gap

```mermaid
sequenceDiagram
    participant K as Kubernetes
    participant Old as Old copy
    participant New as New copy
    K->>New: Start
    New-->>K: Ready
    K->>Old: You will stop. First wait 5 seconds
    Note over K,Old: All others learn that the old copy is gone
    K->>Old: Stop
    Old-->>K: The last requests are answered
```

**Why wait 5 seconds?** Two things happen at the same moment: the old copy is told to stop, and everyone else is told not to use it any more. The second takes a little longer. Without the pause, requests reach a copy that is already closed.

**The old and the new version run side by side for a moment.** So a new version must understand the old database and the old messages. The contract tests from Phase 7 check the messages.

## Memory and processor

| Setting | Value | Why |
|---|---|---|
| Memory, reserved and limit | 640 MB, both the same | What we measured in Phase 6. If both are equal, nobody can take memory that we count on |
| Processor, reserved | 0.1 of one | Kubernetes uses this to find a place for a copy |
| Processor, limit | None | A Java program needs much more at the start than later. A limit would make the start take minutes |

## Who may do what

- **A copy may read only the passwords that it needs.** Order does not see the key of the payment provider.
- **No copy can talk to Kubernetes.** Normally each one gets a key for that. Ours do not need it.
- **Everything is closed first.** Then we open each way that the shop needs, such as Order to Cart. The second port with the metrics stays closed.
- **No root user, no writing to the disk, no extra rights.** Namespace `shop` refuses a copy that asks for more.

## Files

```
deploy/kubernetes/
  shop/       our seven services, the same everywhere
  backing/    what they need, only for a local machine
  local/      puts both together: passwords, ports and number of copies
  cluster.yaml
```

In Phase 9, a folder `aws/` stands next to `local/` and uses the same `shop/`.

The local ports are the same as in Compose. So the smoke test and the customer journeys run against both, without a change.
