# 0017. The outbox row keeps the trace id

**Status:** Accepted, 16 December 2026

**Chosen:** a column `traceparent` in the outbox. The job copies it into the message header. The payment table has the same column.

**Also considered:** a new trace for each message, linked to the first one.

**Why:** the question is always "what happened to this order?". One trace answers it in one picture. Links are the better choice when one message starts thousands of others, which we do not have.

**What it costs us:** a trace of an order can last for hours if the payment provider is down. The time between saving and sending shows as a gap, not as a bar.

**The shared library has its own migrations.** Their numbers are lower than those of the services (0.2 comes before 1), so on an existing database Flyway sees an old number that was never applied. We allow this with `out-of-order`. It is safe here, because the library's tables and the service's tables never depend on each other.

**We change this when** a trace of one order has more than a few hundred parts.
