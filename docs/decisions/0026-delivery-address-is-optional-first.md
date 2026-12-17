# 0026. The delivery address is optional first

**Status:** Accepted, 17 December 2026

**Chosen:** `POST /orders` accepts a `deliveryAddress` but does not require it. The order keeps its own copy.

**Also considered:** making it required at once. And an address book, where the order only points to an address.

**Why optional:** a required field breaks every caller at the moment we deploy. So we go in steps: accept it, let all callers send it, then require it. This is called expand and contract.

**Why a copy:** if a customer moves, the address of an old order must not change. Prices in an order are copied for the same reason.

**The price:** until the last step, orders without an address are possible. The database at least refuses half an address.

**The next step:** require it when the storefront and all test programs send one.
