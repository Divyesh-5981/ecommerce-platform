# Login and gateway

## The path of a request

```mermaid
sequenceDiagram
    actor User
    participant App as Browser app
    participant KC as Keycloak
    participant GW as Gateway
    participant Cart

    User->>App: Log in
    App->>KC: Send the user to the login page
    KC-->>App: Access token, valid for 5 minutes
    App->>GW: GET /api/v1/cart with the token
    GW->>GW: Is the token real and not expired?
    GW->>Cart: The same request and token
    Cart->>Cart: Check the token again, read who it is
    Cart-->>App: This customer's cart
```

An access token is like a festival wristband. Staff look at the band. They do not phone the ticket office each time. The services check the signature with Keycloak's public key, which they fetch once and keep for a few minutes.

## Who may do what

| Request | Who |
|---|---|
| Read products and categories | Everyone |
| Create, change or archive a product | Role `admin` |
| Anything in the cart | A logged-in customer, only their own cart |
| Health | Inside the network only |
| Anything not listed | Nobody |

The last line matters most. A new endpoint is closed until somebody opens it.

How many requests each caller may send is on its own page: [request limits](request-limits.md).

## What each part checks

| Check | Gateway | Service |
|---|---|---|
| Signature, issuer, audience and expiry | Yes | Yes |
| Role | No | Yes |
| "Is this your cart?" | No | Yes |

**Why check twice?** If only the gateway checked, anyone who got into the network could call a service directly and be anyone. The rules about roles live in the service, next to the code they protect.

| Part of the token | Question it answers |
|---|---|
| `iss` (issuer) | Did our Keycloak make it? |
| `aud` (audience) | Was it made for our API, and not for another app in the same Keycloak? |
| `exp` (expiry) | Is it still valid? |
| `sub` (subject) | Who is it? This becomes the cart's key |

## Two addresses for one Keycloak

A browser reaches Keycloak at `localhost:8180`. A container reaches it at `keycloak:8080`. Tokens always name the public address as issuer. So each service gets two settings: the issuer to compare with, and the internal address to fetch keys from. Because both are set, a service also starts when Keycloak is down.

## Clients in Keycloak

| Client | Who uses it | How it logs in |
|---|---|---|
| `storefront` | A person, through the server of the storefront | Authorization code with PKCE, and a secret that only the server knows. The browser gets a cookie and never a token |
| `smoke-customer`, `smoke-admin` | Our test script | Client credentials: a machine logs in as itself |

We do not let scripts send a user's name and password to get a token. The current security guide for OAuth, RFC 9700, says this must not be used.

**Sign-up:** a new customer gives a name and an email address, opens the link in the email, and then chooses a password. In this order, nobody can open an account for the address of somebody else. Orders need a confirmed address anyway.

`LEARNING SHORTCUT`: Keycloak runs in development mode, without HTTPS and without its own database. The shop's setup is loaded from a file at each fresh start. Production needs HTTPS, a database and more than one copy.
