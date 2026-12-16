# 0002. Keycloak instead of our own login service

**Status:** Accepted, 15 December 2026

**Chosen:** Keycloak handles passwords, tokens and roles. Our services only check tokens.

**Also considered:** our own service using the authorization server in Spring Security.

**Why:** password storage, token signing and account recovery are easy to get subtly wrong. Keycloak is tested by many companies.

**What it costs us:** one more thing to run, and we must keep it patched.
