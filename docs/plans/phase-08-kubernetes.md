# Phase 8: Kubernetes on your machine

**Goal:** the shop runs in Kubernetes, survives a lost copy and a lost machine, and gets a new version while customers buy.

**Design:** [kubernetes.md](../architecture/kubernetes.md)

| Step | What we add | What you learn |
|---|---|---|
| 8.1 | A cluster, with Postgres, Kafka, Redis and Keycloak in it | Pods, StatefulSets, disks, and how programs find each other |
| 8.2 | The seven services | Health questions, memory, passwords, and running without rights |
| 8.3 | Rules for who may call whom | Closed by default, also inside the cluster |
| 8.4 | A new version without downtime, and more copies under load | Rolling updates, safe shutdown, autoscaling |
| 8.5 | Failure tests, and a cluster in the pipeline | What Kubernetes repairs by itself, and what it does not |

**Proof at the end:** the smoke test and all five customer journeys pass, the same ones as in Compose. Under constant requests, a new version, a killed copy and an emptied machine cause no failed request.

**Result on 17 December 2026:** all of this holds. What we found on the way is in the [learning note](../learning/phase-08-kubernetes.md).

## Not in this phase

- **Monitoring in the cluster.** This machine does not have the memory for it.
- **HTTPS.** It needs a domain name, so it comes with AWS.
- **Automatic deployment from GitHub.** There is nothing to deploy to until Phase 9.

## Memory

Measured on 17 December 2026: the shop uses about 5.2 GB in Compose, 1.1 GB of it for monitoring. Docker may use 15.5 GB, but Windows had only 4.3 GB free. So Compose and Kubernetes never run at the same time.
