# 0012. An outbox table with a polling job

**Status:** Accepted, 16 December 2026

**Chosen:** messages are saved in an outbox table together with the data. A job in the same service sends them to Kafka. Only one copy of the job sends at a time, held by a lock in Postgres.

**Also considered:** Debezium, which reads the database log, and sending directly after the commit.

**Why:** it needs nothing new to run, and it is easy to test and to explain. Sending directly after the commit loses the message if the service crashes in between.

**What it costs us:** messages leave up to one polling interval later, and the job asks the database even when there is nothing to send.

**We change this when** there are so many messages that one sender cannot keep up. Then Debezium is the next step.
