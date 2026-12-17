# Phase 8 interview questions: Kubernetes

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. How do you bring out a new version without downtime?

**Key points:** new copy first, readiness, pause before stopping, finish open requests, old and new side by side.

**Say it like this:** "Kubernetes starts one new copy and waits until it says it is ready. Then it stops one old copy, and so on, so there are never fewer copies than planned. The part that many people miss is the stop. Kubernetes tells the old copy to stop and tells everyone else not to use it, both at the same time. So for a moment, requests still arrive at a closed door. Our copies wait five seconds first, and then Spring finishes the open requests. I tested it with about 22,000 requests while all seven services were replaced twice, and none failed. Without those five seconds, more than 100 failed. The old and the new version also share the database and the messages for a moment, so each change must fit both."

**Weak answer:** "Kubernetes does that by itself with a rolling update." It does, but with lost requests.

## 2. What is the difference between liveness and readiness? What goes wrong if you mix them up?

**Key points:** restart or no requests, database only in readiness, restart storm, patience.

**Say it like this:** "If liveness fails, the copy is restarted. If readiness fails, it only gets no requests. So the database belongs to readiness. If I put it into liveness, a database that is away for a minute makes all services restart, and they all come back at once when the database is weak. I tried it: I stopped Postgres for 90 seconds. Seven copies got no requests, none was restarted, and ten seconds after Postgres came back all were ready. Kafka is in neither of them, because orders are still accepted without it. And liveness must be patient, because Java can pause for some seconds. Ours needs a whole minute of silence."

**Weak answer:** "I use `/health` for both."

## 3. One request in 685,000 fails with a timeout. Do you care? How do you find the cause?

**Key points:** match the times, look below your own code, make it repeatable, fix, measure again.

**Say it like this:** "I cared, because it happened twice and both times took 0.52 seconds. Our connect timeout was 0.5 seconds. So I looked for what happened half a second earlier, and the network program of the cluster had logged a lost packet at that millisecond. TCP sends a lost first packet again after one second. With our timeout, we gave up before that. Then I made it repeatable and dropped packets on purpose: 99 lost packets, 99 errors. With 1.5 seconds it was 7 of 98, because some lost the second packet too. The lesson for me: a connect timeout below one second turns each lost packet into an error, unless you repeat the call."

**Weak answer:** "That is 99.9999% success, so I ignore it." With a busy network or a weak one, the same mistake hits many more customers.

## 4. A machine in your cluster dies. What happens in the next five minutes?

**Key points:** 50 seconds blind, default of 5 minutes, stateless can be faster, spread copies, be honest about the gap.

**Say it like this:** "For the first 50 seconds nothing, because the cluster does not know it yet. Half of our requests went to the dead machine and hung. Then Kubernetes takes it out, and the copies on the other machine do all the work. But the missing copies come back only after five more minutes by default. I measured 359 seconds. That default protects programs with data on the machine. Ours have none, so I set it to 30 seconds, and now everything is complete after about 95. Two copies of a service go to different machines, or all of this is worth nothing. The 50 seconds stay. A load balancer with its own health checks makes them shorter."

**Weak answer:** "Kubernetes heals itself, so nothing happens."

## 5. Your service is slow under load. You add more copies and it gets worse. Why?

**Key points:** next bottleneck, connections per copy, count the worst case, dead connections.

**Say it like this:** "Often because the copies share something, and that is now full. For us it was the database connections. Each copy kept ten, and Postgres allows 100. On a calm day we used 65. With four copies of Catalog during an update it would be 130, and then new copies cannot even start. I found it when a machine died: Postgres still counted its connections, and a new copy got 'no more slots'. Now each copy has five, so the worst case is 70, and Postgres forgets a dead machine after a minute. If that is not enough one day, a connection pooler such as PgBouncer stands in between. The rule is: before you raise the maximum number of copies, count what each copy takes."

**Weak answer:** "Then I need a bigger database."

## 6. An attacker gets into one of your services. What can they reach?

**Key points:** closed by default, own passwords only, no rights, tested.

**Say it like this:** "As little as possible. Say it is Notification. It can reach its database, Kafka, the mail server and Keycloak. It cannot call Payment, and it cannot send data to the internet. It knows only its own database password. It has no key for Kubernetes, it does not run as root, and it cannot write next to the program. A script tries these things on each change, because a missing rule causes no error. And I tested the script by removing the rules. What is left: Kafka has no logins in my project, so from Notification you could send a false message. I would fix that before real money is involved."

**Weak answer:** "They can't get in, because the gateway checks every token."

## 7. Why Kubernetes at all for seven small services?

**Key points:** honest, what it gives, what it costs, simpler option.

**Say it like this:** "For a small team with seven services, I would first look at something simpler, such as ECS on AWS. Kubernetes gives me repair, updates without a gap, scaling and network rules in one place, and it is the same at each provider. But someone must take care of it and update it every few months. I chose it here to learn it, and I kept it small: plain files, no Helm, no service mesh. It pays off with many teams or many services."

**Weak answer:** "Because everyone uses it."

## Trade-off questions

| Question | Short answer |
|---|---|
| Kustomize or Helm? | Kustomize for our own shop in two places. Helm if others install it with their own settings |
| Postgres in the cluster or managed? | Managed, if you can pay for it. Backups and a second copy are harder than they look |
| Processor limit for Java? | No limit, but reserve enough. Memory needs a limit, with both values the same |
| Scale by processor or by requests? | Processor is simple and fits Catalog, which computes. A service that waits for others needs another number, such as open requests or the length of a queue |
| An Ingress in front of our gateway? | No. It would do the same work twice. On AWS a load balancer stands there |
| Restart or repair by hand? | Let it restart, but find out why. A copy that restarts each night hides a mistake |
