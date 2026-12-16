# Phase 2 interview questions: Cart, caching and calls between services

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. Your cart needs prices from Catalog. Catalog becomes very slow. What happens to your service?

**Key points:** threads waiting, timeout, breaker, smaller answer instead of an error.

**Say it like this:** "Without a timeout, every request waits for Catalog. Soon all threads are waiting, and even requests that do not need Catalog fail. So one slow service takes down the next one. We give Catalog 800 milliseconds and try once more. If half of the recent calls fail, a circuit breaker stops calling for ten seconds. The customer still sees the cart, just without prices. I tested it by freezing the Catalog container. The first three requests took 1.7 seconds, and after that about ten milliseconds."

**Weak answer:** "We add retries." Retries alone make it worse, because a struggling service gets even more calls.

## 2. In which order do you put the retry and the circuit breaker, and why?

**Key points:** retry outside, every try counts, an open breaker ends it.

**Say it like this:** "The retry goes outside. Then the breaker sees every single try, so it opens sooner, and when it is open the retry stops at once. With the breaker outside, two failed tries would count as one. Both orders exist in real systems. What matters is that you choose it, and that the total waiting time still fits. For us that is twice 800 milliseconds plus a short pause."

**Weak answer:** "The framework does that." It does, with an order you should know.

## 3. Which failures do you retry?

**Key points:** safe to repeat, short failures, a limit, jitter, never 4xx.

**Say it like this:** "Only calls that are safe to run twice, and only failures that may go away: timeouts, lost connections and 5xx. Never a 4xx, because my own request was wrong. One retry, with a small random delay so clients do not all come back at the same moment. We had a bug here. I listed the exceptions to retry, and an answer that broke off halfway threw one that was not on my list, so the customer got a 500. A test that sends the answer very slowly found it. Now everything is an outage except a 4xx."

**Weak answer:** "Three retries on everything." For a payment, that could charge the customer three times.

## 4. An admin changes a price. How do you make sure the cache does not show the old one?

**Key points:** remove after commit, the remaining race, expiry, no cache where it must be right.

**Say it like this:** "We remove the entry after the transaction is committed. If you remove it before, another request can read the old row and put it back. There is still a small race: a slow read that started before the update can store the old value afterwards. I accept that, because entries live for at most 60 seconds. Where the price must be right, in the cart and later the order, we do not use the cache."

**Weak answer:** "We use `@CacheEvict`, so it is always correct." Ask yourself when it runs: before or after the commit?

## 5. Redis goes down. What happens?

**Key points:** it depends on the job, two servers, fail fast, readiness.

**Say it like this:** "We have two, because they have opposite jobs. If the cache is down, nobody notices. We log it and read from the database. If the cart store is down, we cannot show a cart, so we answer 503 at once and readiness goes down. When I tested it the first time, we answered 500, so I fixed that. One detail: the Redis client normally queues commands while it is disconnected, so each request would wait for the timeout. We switched that off."

**Weak answer:** "Redis is very stable." So is everything, until the interview question.

## 6. Why keep carts in Redis and not in Postgres?

**Key points:** honest comparison, expiry, durability, what you lose.

**Say it like this:** "Postgres would work, and for a small shop I would not argue against it. Carts change often, need no joins and should disappear after 30 days, and Redis does that for free. It writes changes to disk about once a second, so a crash can lose one second of cart changes. That is fine for a cart. I would not keep orders there."

**Weak answer:** "Because Redis is fast." Is Postgres too slow for this? Usually not.

## 7. A cart may hold 50 different products. Two requests arrive at once when it holds 49. What happens?

**Key points:** check and write in one step, a script in Redis, the link to other races.

**Say it like this:** "One gets in and one gets a 409. If the Java code counted first and then added, both would see 49. So a small script runs inside Redis. It counts and adds, and Redis lets nothing else run in between. We have a test that fires both requests together. It is the same idea as the unique constraint for product codes: let the place that owns the data decide."

**Weak answer:** "I use `synchronized`." That works for one copy of the service, not for two.

## 8. What do you share between microservices?

**Key points:** technical code yes, business classes no, the cost.

**Say it like this:** "Technical promises, like our error format. Not business classes. Cart has its own small product class with only the three fields it needs. It looks like duplicate code, but it means Catalog can add a field without a Cart release. The library has a cost: changing it touches every service, so it stays small."

**Weak answer:** "Nothing, ever" or "all the DTOs". Both miss the trade-off.

## 9. You refactored and the build is green. Are you done?

**Key points:** tests can stop running, counting tests, breaking things on purpose.

**Say it like this:** "Not yet. When I moved our architecture tests to a library, the build was green, but those tests no longer ran. I saw it because the number of tests went down. Since then I check the count, and I remove a protection on purpose to see a test fail. I did that with nine protections in this phase, and two had no test. Now they do."

**Weak answer:** "Yes, the tests passed." Which tests?

## Quick trade-off questions

| Question | Short answer |
|---|---|
| "Set to 3" or "add 3"? | Set. Sending it twice is safe. The cost: with two open tabs, the last one wins |
| Why 60 seconds for the cache? | It is the longest time we accept an old price on a product page. Longer saves more queries and is wrong for longer |
| Why a circuit breaker if you have timeouts? | A timeout limits one call. A breaker stops paying that price on every call |
| Add a new product while Catalog is down? | We refuse with 503. We would rather say "try again" than sell something that does not exist |
| Why did you write the breaker with a library and the retry with Spring? | Spring has a retry built in and no breaker. One extra library for one missing thing |
| REST or events for prices? | REST, because it is simple and always current. A copy of all prices, kept fresh by events, would survive a Catalog outage but is more work and slightly old |
