# 0028. Our own store for answers that all guests share

**Status:** Accepted, 17 December 2026

**Chosen:** the storefront keeps products for 60 seconds and availability for 10 seconds in its own memory. The code has about 25 lines.

**Also considered:** the cache that Next.js has for `fetch`. It is ready to use, and we planned to take it.

**Why not:** that cache sees two requests as different if their headers differ. We must send the address of the guest, because the gateway counts by it ([0025](0025-guest-address-with-a-key.md)). Then:

- **With the address,** every guest gets their own copy, and the cache saves nothing.
- **Without the address,** all guests share one limit again. One of them can use it up with a thousand different searches.

In our own store, the address is not part of the key. All share the answer, and only the guest who causes a real request pays for it.

**The price:** each copy of the storefront has its own memory, and a restart empties it. With answers that live for a minute, this does not matter. The store keeps at most 500 answers, so nobody can fill the memory.

**When we look again:** with many copies of the storefront. Then a shared Redis is the next step.
