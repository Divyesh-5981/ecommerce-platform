# 0027. One set of tests for the real and the pretend API

**Status:** Accepted, 17 December 2026

**Chosen:** the storefront can use the Java backend or a pretend one, which is written with MSW. The same 33 tests run against both. The types come from the API description of the running backend, and Orval generates them.

**Also considered:**

- **Only the real backend.** Honest, but every test needs 21 containers, and the public demo would cost money.
- **Only a pretend one.** Fast, but it shows what we *think* Java does. It can be wrong for months.
- **Pact,** as between our Java services. It is made for services of different teams. Here, one file of tests gives the same safety, and it also checks the pretend API.

**Why:** the first run proved the point. 31 tests passed and two did not, because the pretend search sorted in another order than Postgres.

**The price:** a rule that changes in Java must be changed in the pretend API too. The pipeline tells us when we forget it.

**What it does not cover:** the pretend API has a small search of its own. It does not know that "ran" and "run" are the same word.
