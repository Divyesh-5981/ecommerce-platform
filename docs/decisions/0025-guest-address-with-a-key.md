# 0025. The storefront names its guests, and proves who it is

**Status:** Accepted, 17 December 2026

**Chosen:** the storefront sends the address of each guest in a header, together with a secret key. The gateway believes the address only if the key is right. Both headers stop at the gateway.

**Also considered:**

- **Believe `X-Forwarded-For` from everyone.** Then anyone can invent a new address for each request, and the limit is gone.
- **Believe it only from the storefront's own address.** This is the usual way inside one network. But a hosted storefront has no fixed address.
- **A certificate for the storefront (mTLS).** Stronger, because no secret is sent. It is much more work, and hosting platforms often do not support it.
- **A much higher limit for the storefront.** Then one greedy guest can use it up for all others.

**Why:** all guests come from one server, so without this they share one bucket and block each other.

**The price:** one more secret to keep and to change from time to time. Who steals it can avoid the limit for guests. They still cannot read or change anything, because the key opens no door.

How it works: [Request limits](../architecture/request-limits.md).
