# Phase 3 interview questions: Login and gateway

**How to structure an answer:** the direct answer, the reason, an example from this project, the trade-off. Then stop.

## 1. A request arrives with a JWT. How do you decide whether to trust it?

**Key points:** signature, issuer, audience, expiry, then the role. No call to the login server.

**Say it like this:** "I check four things. The signature, with the public key from Keycloak, so I know nobody changed it. The issuer, so I know it is our Keycloak. The audience, so I know the token was made for our API. And the expiry. After that comes the question whether this person may do this, which is the role. All of it happens inside the service, without calling Keycloak. I have tests with a forged token, an expired one, one for another API and one from another issuer."

**Weak answer:** "I decode it and read the user id." Decoding is not checking. Anyone can write a token.

## 2. The gateway already checks the token. Why check again in every service?

**Key points:** do not trust the network, rules next to the data, small cost.

**Say it like this:** "If only the gateway checks, then anyone who gets into our network can call a service directly and be anyone. One wrong firewall rule would be enough. Checking a signature is cheap. The gateway check is there to refuse bad requests early. The real rules, like who may change products, live in the service that owns the data."

**Weak answer:** "The gateway protects everything behind it." That is true until something else gets behind it.

## 3. How do you make sure customer A cannot see the cart of customer B?

**Key points:** identity from the signed token, never from input, the name of the problem.

**Say it like this:** "The cart's owner is the subject in the signed token. There is no customer id in the address, a header or the body, so there is nothing to change. This kind of bug is called broken object level authorization, and it is the first item on the OWASP list for APIs. Before we had login, we used a header for this and marked it clearly as a shortcut. Now a test sends that old header with someone else's id and gets the attacker's own empty cart."

**Weak answer:** "The frontend only shows your own cart." The attacker does not use your frontend.

## 4. What is the difference between 401 and 403? And what do you return if the login server is down?

**Key points:** who are you, may you, 503 for our own problem, what the client does next.

**Say it like this:** "401 means I do not know who you are, so log in. 403 means I know you, but you may not do this, and logging in again will not help. If we cannot get the keys to check a token, we return 503. By default Spring turned that into a 500 in our setup. A 401 would be worse: the app would log out customers whose tokens are fine."

**Weak answer:** "Both mean no access." The client has to react differently to each.

## 5. Keycloak goes down on a busy evening. What still works?

**Key points:** keys in memory, existing tokens, no new logins, short token life.

**Say it like this:** "Anyone who is logged in can go on, because services check tokens with a key they already have. Browsing needs no login at all. New logins fail, and tokens live for five minutes, so after that more and more people are locked out. I tested it by stopping and by freezing Keycloak. For production I would run more than one copy."

**Weak answer:** "Nothing works." Or "everything works." Both show that nobody tried it.

## 6. A user is fired and blocked in Keycloak. Can they still use the API?

**Key points:** tokens cannot be taken back, short life, the price of instant blocking.

**Say it like this:** "For up to five minutes, yes. A service does not ask Keycloak on each request, so it does not know. That is the price for being fast and independent. Short tokens keep the gap small. If that is not acceptable, for example for payouts, I would ask Keycloak for those few actions, or keep a list of blocked tokens. I would not do it for every request."

**Weak answer:** "The token is deleted." A JWT is not stored on our side, so there is nothing to delete.

## 7. What belongs in an API gateway, and what does not?

**Key points:** routing, early refusal, timeouts. No business rules.

**Say it like this:** "Things that are the same for every request: finding the service, refusing bad tokens, limiting time and later the number of requests. Not business rules. If the gateway knows what a product is, then every team has to change it, and you have a monolith at the front door."

**Weak answer:** "All the security." That leaves the services open from the inside.

## 8. How does a browser app log in without seeing the password?

**Key points:** redirect, code, PKCE, why the code alone is useless.

**Say it like this:** "The app sends the user to Keycloak, and the password is typed there. Keycloak sends the browser back with a short code, and the app swaps it for a token. With PKCE the app first creates a secret and sends only a hash of it. When it swaps the code, it shows the secret. So a stolen code is useless. I tried it with a wrong secret, and Keycloak refused."

**Weak answer:** "The app sends the username and password to Keycloak." This is the old way, and the current guidelines forbid it.

## 9. How do you test security?

**Key points:** test the refusals, real tokens, remove the protection, check the good case first.

**Say it like this:** "I mostly test what must not work. Our tests sign real tokens with a test key, so the real checks run. Then I removed ten protections one at a time. Four times all tests stayed green. In one case my test setup had hidden the real configuration. In another, the setting turned out to be useless, so I deleted it. And I learned to check the good case first. One of my attack rounds looked perfect, but only because I was sending an empty token."

**Weak answer:** "We turn security off in tests." Then you test everything except the part that matters.

## Quick trade-off questions

| Question | Short answer |
|---|---|
| Keycloak or your own login? | Keycloak. Passwords and recovery are easy to get wrong. The cost is one more system to run and update |
| Tokens or sessions? | Tokens, because many services can check them alone. Sessions are easier to end at once |
| Roles in the gateway or in the service? | In the service, next to the data. The cost is a few lines in each service |
| Why no CSRF protection? | CSRF works because browsers send cookies by themselves. Our token is sent by code, on purpose |
| Where does a browser app keep the token? | In memory, not in local storage, where any injected script can read it. The cost is a new login step after a page reload |
| Spring Cloud Gateway or Nginx? | Spring, because our token checks and tests are already in it. Nginx is a good choice for pure routing |
