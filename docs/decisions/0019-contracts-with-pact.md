# 0019. Contracts with Pact, kept in this repository

**Status:** Accepted, 17 December 2026

**Chosen:** Pact JVM 4.7.7. The contract files are in `contracts/`.

**Also considered:** Spring Cloud Contract, shared Java classes for messages, and JSON Schema with a schema registry.

**Why not Spring Cloud Contract:** Spring stopped maintaining it in July 2026 and gave it to [another project](https://spring.io/blog/2026/07/06/spring-cloud-contract-transition-to-stubbornsh/). It is not in Spring Cloud 2026.0.

**Why not shared classes:** a change would compile everywhere, and break anyway. Services are deployed one after the other, so for some minutes an old and a new version talk to each other. Shared classes hide this, and every service has to be released together.

**Why not a schema registry:** it checks the form of a message, not what a receiver needs. It is the better choice with many teams and hundreds of message types.

**Why files in git and no Pact Broker:** a broker is a server that stores contracts and knows which version runs where. With several repositories we would need it. With one repository, git does the job.

**What it costs us:** Pact brings Kotlin and more than 100 other libraries into the tests. They never reach production.

**Pact reports usage numbers to its makers by default.** We switch this off in the parent build file.
