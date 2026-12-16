# 0008. A shared library for technical code only

**Status:** Accepted, 16 December 2026

**Chosen:** `libs/service-support` holds the error format, API versioning and Redis safety settings. `libs/service-test-support` holds the architecture rules for tests.

**Also considered:** copying the code into every service.

**Why:** the error format is a promise that all services make together. Six copies would drift apart.

**The line we do not cross:** no business classes. Cart has its own small `CatalogProduct` class and does not import one from Catalog. If both used one `Product` class, a change for Catalog would force a release of Cart.

**What it costs us:** a change in the library touches every service, so it must stay small and boring.

## Added later

16 December 2026: Order needed three things that Cart or Catalog already had: safe calls to another service, the customer id from the token, and the page format. They are technical and were about to exist twice, so they moved here. Money did not move. It is a business class, so each service keeps its own.
