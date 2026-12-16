# 0006. Java 25 and Spring Boot 4.2

**Status:** Accepted, 15 December 2026. Versions checked the same day.

| Tool | Version | Why this one |
|---|---|---|
| Java | 25 | Current long-term support release. 26 and 27 are short-lived |
| Spring Boot | 4.2.0 | Latest stable. Supports Java 17 to 27 |
| Spring Cloud | 2026.0.0 | The release built for Boot 4.2. Needed from Phase 2 |
| Kafka | 4.4.0 | Latest stable, and the client version Boot 4.2 manages |
| Testcontainers | 2.0.5 | Managed by Boot |
| Flyway | 12.11.0 | Managed by Boot. A newer major version exists, but Boot has not moved to it |
| springdoc-openapi | 3.3.0 | Built against Boot 4.2.0 |

**Rule:** when Spring Boot manages a version, we use that version. The Boot team tests the set together. We override one only for a security fix, and we write down why.

**Avoid in new code:** `RestTemplate` and `TestRestTemplate` are deprecated in this generation. We use `RestClient` and `RestTestClient`.

**Sources:** [Oracle Java roadmap](https://www.oracle.com/ie/java/technologies/java-se-support-roadmap.html), [Maven Central](https://repo1.maven.org/maven2/org/springframework/boot/spring-boot-dependencies/4.2.0/), [Spring Boot 4.2 release notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes), [Spring Cloud 2026.0.0](https://spring.io/blog/2026/11/20/spring-cloud-2026-0-0-has-been-released/)
