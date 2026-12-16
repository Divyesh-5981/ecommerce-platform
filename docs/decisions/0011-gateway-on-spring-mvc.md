# 0011. Spring Cloud Gateway in its MVC form

**Status:** Accepted, 16 December 2026

**Chosen:** Spring Cloud Gateway Server Web MVC 5.1.

**Also considered:** its reactive form (WebFlux), and a ready-made proxy such as Nginx or Traefik.

**Why:** it works like our other services, so security, errors and tests are written the same way. The reactive form handles more open connections with fewer threads, but needs another programming style. We have no traffic that requires it.

**Why not Nginx or Traefik:** they route well, and many companies use them. Checking Keycloak tokens there needs extra modules, and we would learn less Java.

**We change this when** the gateway runs out of threads while the services behind it are not busy.

**Sources:** [Gateway Server Web MVC](https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webmvc.html), [Maven Central](https://repo1.maven.org/maven2/org/springframework/cloud/spring-cloud-starter-gateway-server-webmvc/)
