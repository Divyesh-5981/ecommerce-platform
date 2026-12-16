# 0013. Order leads the saga

**Status:** Accepted, 16 December 2026

**Chosen:** orchestration. Order tells each service what to do next and waits for the answer.

**Also considered:** choreography, where each service reacts to the events of others and nobody is in charge.

**Why:** one place shows where an order is and what comes next. With choreography, that knowledge is spread over four services, which is hard to follow when a payment fails.

**What it costs us:** Order knows about every step. It must not start to do the work of the others.
