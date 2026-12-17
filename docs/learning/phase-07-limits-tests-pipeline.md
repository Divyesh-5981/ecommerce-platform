# Phase 7: what we built and why

The designs have the diagrams: [request limits](../architecture/request-limits.md) and [testing and pipeline](../architecture/testing.md).

## Words you need first

| Word | Meaning |
|---|---|
| Rate limit | How many requests one caller may send in a given time |
| Token bucket | Each request takes a token out of a bucket. New tokens drop in at a steady speed |
| Fail open | If the protection itself breaks, everyone may pass |
| Contract | A file that says what one service needs from another |
| Consumer, provider | The one who receives the data, and the one who sends it |
| End-to-end test | A test that uses the whole running system, like a customer |
| CVE | The public number of a known security weakness |
| Digest | A fingerprint of a file. If one letter changes, the fingerprint changes |

## 7.1 Request limits

Think of a bakery that gives each customer one basket. You can fill it quickly. Then you wait until the next bread is ready. The other customers still get theirs.

- **What:** each customer may send 100 requests at once and then 5 per second. New orders have a stricter limit. Callers without a login share one bucket per address.
- **Why in the gateway?** A refused request should cost as little as possible. It never reaches a service.
- **Why in Redis?** With three gateways, counters in memory would allow three times as much.
- **How it works:** a small script runs inside Redis. It reads the bucket and changes it in one step, so two requests cannot take the same last token.
- **If Redis is gone, everyone may pass.** The limit protects from a rare problem. It must not become the bigger problem. An alert says that the limits are off.

| Wrong way | Right way |
|---|---|
| Read the number, then write it back | One step inside Redis. Between reading and writing, others read the same number |
| Trust the header `X-Forwarded-For` | Use the address of the connection. Anyone can write anything into a header |
| Limit each IPv6 address alone | Limit the first 64 bits. One home has more addresses than we could ever count |
| Answer 429 and nothing else | Add `Retry-After`, so a good program knows when to come back |

One greedy customer with 60 connections, for 12 seconds, next to a normal customer:

| | Greedy customer | Normal customer |
|---|---|---|
| Nobody is greedy | | Half within 10 ms, slowest 74 ms |
| With limits | 83 answers, 68,590 refused | Half within 12 ms, slowest 84 ms |

- **Best practice in production?** Yes. Large shops also put a service such as Cloudflare in front, because an attack from thousands of addresses does not stop at our gateway.
- **Interview angle:** "How would you build a rate limiter for several servers?"

## 7.2 Contract tests

Order's tests fake Inventory. Inventory's tests fake Order. It is like two people who practise a dance alone. Both are perfect, and on stage they step on each other's feet.

- **What:** the receiver writes down what it needs. The sender must prove that it really sends it. 3 REST calls and 10 messages are covered.
- **Why is it so important here?** A listener ignores messages that it does not know. A renamed message would give no error. Orders would just wait.
- **How it works:** Inventory's test writes `contracts/inventory-service-order-service.json`. Order's test starts a real order, takes the real message out of Kafka, and compares.
- **The sender may add fields.** It only fails if it breaks something that somebody uses. That is why the receiver writes the contract.
- **Best practice in production?** Yes. With several repositories, the files live on a server called a Pact Broker.
- **Common mistake:** checking example values. "The price is 49.50" would fail with the next price. "The price is a number" is what we need.
- **Interview angle:** "All tests are green and production is broken. How can that be?"

## 7.3 End-to-end tests

- **What:** five journeys through the running shop. A customer buys something, has a refused card, races for the last item, orders while Payment is down, or sends too much.
- **Why only five?** They need the whole system, and when one fails, it says "broken" and not where. We have 342 smaller tests that do say where.
- **A real login.** The test opens Keycloak's login page, sends the password, gets a code, and swaps it for a token. That is what the storefront will do later.
- **Each journey sells its own product.** So they cannot disturb each other, and we can run them again and again.
- **The smoke test is short now.** It answers one question in 13 seconds: is the shop up, and can it sell?
- **Common mistake:** waiting for a fixed time, such as "sleep 5 seconds". It is too long on a good day and too short on a bad one. We look again until it is true, with a limit.
- **Interview angle:** "What belongs in an end-to-end test?"

## 7.4 The pipeline

- **What is new:** it fails if a contract changed, scans our images for known weaknesses, and runs the journeys. It also runs every Monday, because weaknesses are found in old code too.
- **The scanner gets a file and no access to Docker.** In March 2026, attackers changed a well-known scanner. A tool that checks security should not be able to take over the machine.
- **It fails only for serious weaknesses that have a fix.** A check that we cannot satisfy teaches people to ignore checks.
- **Interview angle:** "What does your pipeline prove?"

## 7.5 Breaking it on purpose

A check that never failed has proved nothing. So we broke things:

| What we broke | Who noticed |
|---|---|
| Eight protections of the request limits, one by one | The tests of the gateway, all eight |
| Eight promises between services, such as a renamed message | The contract tests, all eight |
| A contract file was changed | The contract check |
| Images with an old Tomcat | The image scan |
| The limits were far too high | The journey of the greedy customer |
| The gateway had a wrong address for Cart | Smoke test and journeys |
| Notification did not run | Smoke test and journeys |
| Payment had a wrong key for the provider | **Nobody, at first** |

The last one was a real gap. Our stand-in for the provider accepted every key. Now it refuses a wrong one, and the smoke test notices. The waiting orders were paid as soon as the key was right again.

## What went wrong, and what it taught us

- **The popular library was too slow for our case.** We first used Bucket4j. 200 requests at once for one customer took up to 0.9 seconds, because it reads, calculates and writes again if somebody else was faster. We give Redis 100 ms. So one greedy customer could have switched off the limits for everyone. Our own script is short and has no such problem.
- **Frozen at the start is a case of its own.** We had tested a Redis that dies and one that freezes. Then we started the gateway while Redis was frozen, and requests took 5 seconds. The first connection is made behind a lock, so all others stood in line. Now the gateway connects before it reports that it is ready.
- **A test library changed the program under test.** After we added Pact, tests for refused requests failed. Spring picks its HTTP client from what it finds, and Pact brings another one. That one repeats a refused request by itself. In production, any library could have done this to us, also for calls to the payment provider. Now each service names its client in the settings.
- **A scan that scanned nothing.** The first version could not read the image. The option `--quiet` hid the error. We only noticed because we asked: would it also say something if there were a problem?
- **Then it found a real one at once.** Tomcat had two critical weaknesses. Spring Boot had no update yet, so we set the version ourselves. The comment in `pom.xml` says when to remove it.
- **A hidden error in our own command.** We built the images and only looked at the last three lines. The build had failed, and we tested the old images. Always check the result, not the last lines.
- **`localhost` is special.** Our login test sent no cookies. They are marked "only for encrypted connections". Browsers make an exception for `localhost`, Java does not.
- **A pause of 11.6 seconds.** Once, the gateway stood still while Java cleaned up its memory. Normally this takes 0.2 seconds. The laptop had only 2.6 GB of free memory, so Windows had most likely moved parts of Docker to the disk. We did not change the code for this. In production, such a pause is a reason to look at the memory of the machine first.
- **The first second after a start is slow.** Without limits, 60 requests at the first moment got a 503. Order needed 5.6 seconds for one memory cleanup, also most likely because of the full laptop. Later runs had no errors.

## Known limits

- The versions of the scanners are written in scripts, so Dependabot does not update them. Their lists of weaknesses do update themselves.
- Contracts cover what services say to each other. They do not cover Keycloak or the payment provider.
- If you start a single contract test and not its whole class, the contract file is incomplete. The contract check notices it.
- All callers without a login share one bucket on your machine, because Docker hides their addresses.
