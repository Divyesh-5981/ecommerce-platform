# 0014. A job takes the payments, not the listener

**Status:** Accepted, 16 December 2026

**Chosen:** the Kafka listener only saves the payment. A job claims waiting payments, calls the provider without an open transaction, and saves the result.

**Also considered:** calling the provider directly in the listener.

**Why:** a payment can stay without an answer for hours. In the listener it would block every payment behind it in the same partition, and hold a database connection during each call. With a table, each payment waits for itself.

**What it costs us:** one more moving part, and up to 200 ms until a payment starts.

**We change this when** a second service needs the same job. Then it moves to the shared library.
