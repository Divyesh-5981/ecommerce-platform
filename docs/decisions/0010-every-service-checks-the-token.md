# 0010. Every service checks the token

**Status:** Accepted, 16 December 2026

**Chosen:** the gateway rejects bad tokens early, and every service checks the token again and applies its own rules.

**Also considered:** the gateway checks the token and passes the customer id on in a header.

**Why:** with the header, every service trusts anyone who can reach it. One mistake in the network setup would open all carts. Checking a signature takes very little time, so there is little to gain by skipping it.

**What it costs us:** every service needs the Keycloak settings. The shared library keeps that to a few lines.
