# Decisions

One short record per important choice. We do not rewrite old records. If we change our mind, we add a new one that replaces the old.

| # | Decision | Status |
|---|---|---|
| [0001](0001-microservices.md) | Microservices instead of a monolith | Accepted |
| [0002](0002-keycloak-for-login.md) | Keycloak instead of our own login service | Accepted |
| [0003](0003-one-repo-with-maven.md) | One repository, built with Maven | Accepted |
| [0004](0004-postgresql-18.md) | PostgreSQL 18, not 19 | Accepted |
| [0005](0005-api-version-in-path.md) | API version in the URL path | Accepted |
| [0006](0006-platform-versions.md) | Java 25 and Spring Boot 4.2 | Accepted |
| [0007](0007-two-redis-servers.md) | Two Redis servers with different settings | Accepted |
| [0008](0008-shared-technical-library.md) | A shared library for technical code only | Accepted |
| [0009](0009-retry-and-circuit-breaker.md) | Spring for retries, Resilience4j for the circuit breaker | Accepted |
| [0010](0010-every-service-checks-the-token.md) | Every service checks the token | Accepted |
| [0011](0011-gateway-on-spring-mvc.md) | Spring Cloud Gateway in its MVC form | Accepted |
| [0012](0012-outbox-with-a-polling-job.md) | An outbox table with a polling job | Accepted |
| [0013](0013-order-leads-the-saga.md) | Order leads the saga | Accepted |
| [0014](0014-payments-run-in-a-job.md) | A job takes the payments, not the listener | Accepted |
| [0015](0015-order-keeps-the-contact-email.md) | Order keeps the contact email | Accepted |
| [0016](0016-prometheus-tempo-loki.md) | Prometheus, Tempo and Loki, with Micrometer in the code | Accepted |
| [0017](0017-trace-id-in-the-outbox.md) | The outbox row keeps the trace id | Accepted |
| [0018](0018-limits-with-a-redis-script.md) | Request limits with a short script inside Redis | Accepted |
| [0019](0019-contracts-with-pact.md) | Contracts with Pact, kept in this repository | Accepted |
| [0020](0020-kubernetes-with-kind-and-kustomize.md) | Kubernetes with kind and Kustomize | Accepted |
| [0021](0021-nextjs-storefront-with-its-own-server.md) | A Next.js storefront that keeps the login on its server | Accepted |
| [0022](0022-tools-of-the-storefront.md) | The tools of the storefront | Accepted |
| [0023](0023-content-security-policy-with-a-nonce.md) | A content security policy with a nonce | Accepted |
| [0024](0024-product-search-in-postgres.md) | Product search in Postgres | Accepted |
| [0025](0025-guest-address-with-a-key.md) | The storefront names its guests, and proves who it is | Accepted |
| [0026](0026-delivery-address-is-optional-first.md) | The delivery address is optional first | Accepted |
| [0027](0027-one-set-of-tests-for-both-apis.md) | One set of tests for the real and the pretend API | Accepted |
| [0028](0028-our-own-store-for-shared-answers.md) | Our own store for answers that all guests share | Accepted |
| [0029](0029-components-copied-and-made-ours.md) | Components are copied in and made ours | Accepted |
| [0030](0030-motion-in-css-first.md) | Motion in CSS first, the Motion library later | Accepted |
| [0031](0031-colors-chosen-on-the-server.md) | Light or dark is chosen on the server | Accepted |
| [0032](0032-screenshots-in-one-linux-image.md) | Screenshots are compared in one Linux image | Accepted |
| [0033](0033-catalog-pages-arrive-whole.md) | Catalog pages arrive whole, without streaming | Accepted |
| [0034](0034-photos-made-when-we-build.md) | Product photos live in the storefront and are sized when we build | Accepted |
