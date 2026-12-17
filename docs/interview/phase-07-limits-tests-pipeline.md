# Phase 7 interview questions: Request limits, contract tests, end-to-end tests and the pipeline

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. One customer sends 5,000 requests per second. What happens to the others?

**Key points:** token bucket per customer, shared counter, after the token check, 429 with Retry-After, measured.

**Say it like this:** "They do not notice. The gateway gives each customer a token bucket: 100 requests at once, then 5 per second. When the bucket is empty, the answer is 429 with a Retry-After header. The bucket is in Redis and not in memory, because with three gateways each one would count for itself and allow three times as much. I tested it with one greedy customer on 60 connections next to a normal one. The greedy one got 83 answers and 68,000 refusals. Half of the normal customer's requests took 12 milliseconds or less, about the same as without any load."

**Weak answer:** "I would scale up the service." Then you pay for the mistake in somebody's loop, and the loop gets faster too.

## 2. Your limit needs Redis. Redis stops answering. What now?

**Key points:** fail open, circuit breaker, frozen is worse than dead, alert.

**Say it like this:** "The gateway lets everyone pass. The limit protects against a rare problem, so it must not stop all customers when Redis has trouble. For a login check I would decide the other way round. The hard case is not a dead Redis but a frozen one, because each request waits for the timeout. So there is a timeout of 100 milliseconds and a circuit breaker that stops asking after a few failures. I also found a gap there: if the gateway started while Redis was frozen, all requests waited in line for the first connection, and that took 8 seconds. Now the gateway tries to connect before it reports ready. And because nobody would notice that the limits are off, an alert says so."

**Weak answer:** "Redis is a cluster, so it does not fail."

## 3. All tests of Order and Inventory are green. Can the shop still be broken?

**Key points:** each side fakes the other, hand-written JSON, ignored message types, consumer-driven contract.

**Say it like this:** "Yes. Order's tests fake Inventory, and Inventory's tests fake Order. If Order renames a message, both stay green. In my shop it would even be silent, because a listener ignores types it does not know. Every order would just wait. Contract tests close this gap. Inventory's test writes down what it needs from Order, as a file. Order's test starts the real flow, takes the real message out of Kafka and compares it with that file. I broke eight of these promises on purpose, and all eight were noticed, with a message such as 'customerId is missing, and the cart service needs it'."

**Weak answer:** "We share a library with the message classes, so that cannot happen." Services are deployed one after the other. For some minutes the old and the new version talk to each other, and the shared class hides exactly that.

## 4. Why don't you test everything end to end? That is what the customer sees.

**Key points:** slow, says only "broken", few journeys, what only they can find.

**Say it like this:** "Because such a test tells me that something is broken, but not what. And it needs the whole system. I have about 340 smaller tests and only five journeys. A journey must show something that no smaller test can: settings, routes, the real login page, and a service that is really stopped and started again. For example, one journey stops Payment, places an order, starts Payment and waits until the order is paid. The rule 'two people cannot buy the last item' is tested in detail inside Inventory, where I can create the exact race."

**Weak answer:** "End-to-end tests are always flaky, so I avoid them." Then nobody checks that the parts fit together.

## 5. You added a test library, and tests that had nothing to do with it failed. Tell me how you found the cause.

**Key points:** read before guessing, two changes at once, classpath decides, name it in the settings.

**Say it like this:** "I had changed two things together: the Tomcat version and the contract test library Pact. Tomcat was my first suspect. But in the log I saw the name of an HTTP client that we don't use. Spring picks its HTTP client from what it finds on the classpath, and Pact had brought another one. That client repeats a request by itself after a 429 or 503. So my tests for 'this is refused' saw a success. The real danger was production: any library could have changed how we call the payment provider. Now each service names its client in the settings, and only the contract tests see that library."

**Weak answer:** "I ran the build again until it was green."

## 6. What does your pipeline check before you trust a change?

**Key points:** cheap first, each check was seen failing, scan only what can be fixed, weekly run.

**Say it like this:** "First the cheap things: format and code rules. Then all tests with real Postgres, Kafka and Redis, and that no contract has changed without a review. Then it builds the images and scans them for known weaknesses. It starts the whole system, buys something, follows that order through metrics, logs and traces, and goes through five customer journeys. I made each check fail once on purpose. That was worth it: my first version of the image scan could not read the image at all, and a quiet option hid the error. When it worked, it found two critical weaknesses in Tomcat on the first run. It also runs every Monday, because new weaknesses are found in old code."

**Weak answer:** "It runs the tests and deploys."

## 7. A scan reports a critical weakness in a library that your framework manages. What do you do?

**Key points:** is there a fix, newer framework first, override with an end date, rescan.

**Say it like this:** "First I look whether a newer version of the framework has the fix, because then everything still fits together. Spring Boot had none yet, so I set the version of Tomcat myself, in one place for all services, with a comment that says when to remove it. Small steps only: the next patch version, not the next major one. Then all tests run, and the scan runs again on the finished images. If there were no fix, I would check whether we use the weak part at all, and protect it from outside until there is one."

**Weak answer:** "I add it to the ignore list, because the pipeline must be green."

## Trade-off questions

| Question | Short answer |
|---|---|
| Limit in the gateway or in each service? | The gateway, because it stops the request before it costs anything. A service can add its own limit for one expensive thing |
| Token bucket or a fixed number per minute? | With a fixed window, somebody can send everything at the end of one minute and again at the start of the next. A bucket has no such edge |
| Contract files in git or a broker? | Git works for one repository. With several, a broker also knows which version runs where |
| Contract test or schema registry? | A registry checks the form. A contract checks what the receiver really needs. With many teams you may want both |
| Should a new weakness stop all changes? | Only if a fix exists and it is serious. Otherwise people learn to ignore the check |
| Should end-to-end tests run on every change? | While they take a minute, yes. When they take 30, run a few on each change and all of them at night |
