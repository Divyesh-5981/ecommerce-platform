# 0005. API version in the URL path

**Status:** Accepted, 15 December 2026

**Chosen:** `/api/v1/products`, using the API versioning built into Spring.

**Also considered:** a version header, which keeps URLs clean.

**Why:** the version is visible in logs, browsers and gateway rules, and it is easy to test by hand.

**What it costs us:** the URL changes when the version changes.

**Watch out:** Spring then expects a version in every path. Unversioned paths such as health checks need an explicit rule.

**Source:** [Spring API versioning](https://docs.spring.io/spring-framework/reference/web/webmvc-versioning.html)
