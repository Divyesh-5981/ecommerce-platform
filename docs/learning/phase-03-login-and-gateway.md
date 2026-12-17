# Phase 3: what we built and why

The [design](../architecture/login-and-gateway.md) has the diagrams and the list of who may do what.

## Words you need first

| Word | Meaning |
|---|---|
| Authentication | Who are you? A failure is 401 |
| Authorization | May you do this? A failure is 403 |
| OAuth 2 | The rules for giving an app limited access without giving it your password |
| OpenID Connect | A layer on top that also tells the app who logged in |
| JWT | A signed text with facts, such as "this is Alice, valid until 10:05". Anyone can read it. Only Keycloak can make it |
| Role | A group of rights, such as `admin` |

## 3.1 Keycloak

- **What:** a ready-made login server. Our shop's users, roles and clients are in one file, `docker/keycloak/shop-realm.json`.
- **Why a file:** everyone gets the same setup, and a change shows up in git. Clicking in an admin page leaves no trace.
- **How a browser logs in:** the app sends you to Keycloak. You type your password there, never in the app. Keycloak sends back a short code, and the app swaps the code for a token.
- **What PKCE adds:** the app first makes up a secret and sends only its fingerprint. To swap the code, it must show the secret. A thief who steals the code has no secret. We tried it: "PKCE verification failed".
- **Best practice in production?** Yes, with HTTPS, a database and more than one copy. Ours is marked `LEARNING SHORTCUT`.
- **Common mistakes:** sending a user's password from a script to get a token. The security guide RFC 9700 forbids it, so our test script logs in as a machine. Also giving every client every role: Keycloak warned us about that, and each client now gets only the role it needs.
- **Interview angle:** "What happens, step by step, when a user clicks log in?"

## 3.2 Checking the token in Catalog

- **What:** everyone reads, admins write, and everything else is closed.
- **How it works:** the service fetches Keycloak's public key once and checks the signature by itself. There is no call to Keycloak per request.
- **Why closed by default:** if you forget a rule for a new endpoint, someone complains that it does not work. With open by default, nobody complains, and you find out from an attacker.
- **Best practice in production?** Yes.
- **Common mistake:** checking only the signature. A valid token made for another app in the same Keycloak also has a good signature. The audience check stops it.
- **Interview angle:** "How do you validate a JWT?"

The side door: Spring serves version 1 at `/api/v1/products` and at `/api/1/products`. A rule for only the first leaves the second open. Our rules use `/api/*/products/**`, and a test tries both.

## 3.3 The customer comes from the token

| Wrong way | Right way |
|---|---|
| The client sends `X-Customer-Id: alice` and we believe it | We read `sub` from the signed token |

- **Why:** a client can send any header. It cannot change a signed token.
- **Common mistake:** this has a name, IDOR or "broken object level authorization". Example: `/carts/123` works, so you try `/carts/124`. Our cart has no id in the address, so there is nothing to try.
- **Best practice in production?** Yes.
- **Interview angle:** "How do you stop customer A from seeing the data of customer B?"

## 3.4 The gateway

- **What:** one address for the outside world. It finds the right service, refuses bad tokens and limits waiting time. The ports of the services are closed.
- **What it does not do:** decide who may do what, or know anything about products and carts.
- **Best practice in production?** Yes. Large companies often buy this part.
- **Common mistake:** business rules in the gateway. Then every team waits for the gateway team.
- **Interview angle:** "What belongs in an API gateway?"

## 3.5 Attacks and outages

All on the running system, with real tokens:

| Attack | Answer |
|---|---|
| Added the role `admin` to a real token by hand | 401, the signature no longer fits |
| A token with the algorithm `none` | 401 |
| The ID token instead of the access token | 401, it is made for the app and not for our API |
| The token in the address instead of the header | 401. Addresses end up in logs, so we do not accept it |
| `/api/v1/cart/..;/products` and similar tricks | 400 |
| Calling a service directly | No open port |

| Outage | What the customer got |
|---|---|
| Keycloak stopped, keys already known | Everything worked. Only a new login fails |
| Keycloak frozen, keys not known | 503 in 1 s. Reading products still worked |
| Keycloak back | Works again at once after a freeze. After a full stop up to 10 s later, because Java remembers for 10 s that the name was not found |
| Cart stopped | 503 at once |
| Catalog frozen | 503 in 5 s, the limit of the gateway |

**Why 503 and not 401 when the keys are missing?** A 401 tells the app "this token is bad", and it logs the customer out. The token is fine. We are the ones with the problem.

## What went wrong, and what it taught us

- **A test that proved nothing.** Our first round of attacks all got 401, which looked perfect. But the login in the test script had failed, and we were sending an empty token. Check that the good case works before you trust the bad one.
- **The test setup hid the real settings.** We removed the issuer check, and all tests stayed green, because the fake Keycloak set the issuer itself. It now fills the same two variables as Compose.
- **The API docs showed our internal address.** They now use a relative one.
- **A commit that did not build.** We committed before reading the test result. The commit now happens only if the build passes.

## Known limits

- A token stays valid until it expires, even if the user is blocked in the meantime. That is why ours live for 5 minutes.
- At the end of this phase there was no limit on requests per customer. We added it in [Phase 7](phase-07-limits-tests-pipeline.md).
- The gateway waits up to 5 s for a frozen service. Cart needs almost 2 s when Catalog is down, so a limit per route would be better.
