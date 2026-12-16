# Phase 3: Login and gateway

**Status:** Done, 16 December 2026. [What we learned](../learning/phase-03-login-and-gateway.md)

**Goal:** customers log in, admins are the only ones who change products, and the outside world reaches only one address.

**Design:** [login-and-gateway.md](../architecture/login-and-gateway.md)

| Step | What we add | What you learn |
|---|---|---|
| 3.1 | Keycloak with the shop's users, roles and clients in one file | OAuth 2, OpenID Connect, what is inside a token |
| 3.2 | Catalog: anyone reads, only admins write | Checking a token, 401 and 403, closed by default |
| 3.3 | Cart: the customer comes from the token | Why identity must never come from a header the client controls |
| 3.4 | The gateway, and no other open port | Routing, what belongs in a gateway and what does not |
| 3.5 | Attacks and outages on the running system | Forged and expired tokens, Keycloak down |

## Not in this phase

The login page inside a storefront, and rate limits. A rate limit needs real traffic numbers, so it comes after the metrics in Phase 6.
