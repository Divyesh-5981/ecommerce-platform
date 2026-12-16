# 0001. Microservices instead of a monolith

**Status:** Accepted, 15 December 2026

**Chosen:** one gateway and six services: Catalog, Cart, Order, Inventory, Payment, Notification.

**Also considered:** a modular monolith, which is one program with clear internal boundaries.

**Why:** the goal is to learn and show distributed systems skills. For a real shop of this size, the modular monolith would be the better choice. It is cheaper to run and easier to debug.

**What it costs us:** calls between services can fail, data is spread out, and there is more to run and monitor.
