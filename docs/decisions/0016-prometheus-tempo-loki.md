# 0016. Prometheus, Tempo and Loki, with Micrometer in the code

**Status:** Accepted, 16 December 2026

**Chosen:** the code only knows Micrometer, the measuring library that comes with Spring Boot. Prometheus asks the services for metrics. The services send traces to Tempo in the OTLP format. Alloy collects logs from the containers and gives them to Loki.

| Also considered | Why not |
|---|---|
| The all-in-one image `grafana/otel-lgtm` | One container is easier, but it is made for development and has no Alertmanager. Our alert rules should work unchanged in production |
| Sending metrics instead of being asked | If Prometheus asks and gets no answer, we know that the service is down. If a service stops sending, it could also just be quiet |
| Services send their logs themselves | A slow log server could slow them down, and the last lines before a crash are lost |
| The OpenTelemetry Java agent | It measures more without code, but it is a second program inside ours, and hard to explain when it goes wrong |
| Elasticsearch for logs | Finds any word quickly, but needs several times the memory |

**Why:** each tool does one job, and all of them are common in job descriptions. OTLP is a standard, so we can replace Tempo without touching the code.

**What it costs us:** six more containers. Together they need about 1 GB when little happens, and up to 2 GB under load.

**Versions, checked 16 December 2026:** Prometheus 3.17.0, Alertmanager 0.35.1, Grafana 13.4.0, Tempo 3.1.2, Loki 3.7.11, Alloy 1.23.0.

**Sources:** [Spring Boot: Observability](https://docs.spring.io/spring-boot/reference/actuator/observability.html), [Spring Boot: Tracing](https://docs.spring.io/spring-boot/reference/actuator/tracing.html), [docker-otel-lgtm](https://github.com/grafana/docker-otel-lgtm)
