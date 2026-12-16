#!/usr/bin/env bash
# Run it right after smoke-test.sh. Follows a paid order from a log line to its trace, and checks that
# Prometheus gets the numbers of every service.
set -euo pipefail

PROMETHEUS=${PROMETHEUS_URL:-http://127.0.0.1:9090}
LOKI=${LOKI_URL:-http://127.0.0.1:3100}
TEMPO=${TEMPO_URL:-http://127.0.0.1:3200}
SERVICES="api-gateway order-service cart-service catalog-service inventory-service payment-service notification-service"

# New data needs a moment to arrive, so every check gets a minute.
within_a_minute() {
  local what=$1
  shift
  for _ in {1..30}; do
    if "$@"; then
      echo "ok    $what"
      return
    fi
    sleep 2
  done
  echo "FAIL  $what"
  exit 1
}

all_services_answer() {
  curl -sS --get "$PROMETHEUS/api/v1/query" --data-urlencode 'query=sum(up{job="services"})' | grep -qF ',"7"]'
}

finds_a_paid_order_in_the_logs() {
  trace=$(curl -sS --get "$LOKI/loki/api/v1/query_range" --data-urlencode 'query={service="order-service"} |= "is CONFIRMED"' \
    --data-urlencode since=3m --data-urlencode limit=1 | grep -oE 'traceId[^0-9a-f]+[0-9a-f]{32}' | grep -oE '[0-9a-f]{32}$') || return 1
}

trace_has_every_service() {
  local found
  found=$(curl -sS -H 'Accept: application/json' "$TEMPO/api/traces/$trace") || return 1
  for service in $SERVICES; do
    grep -qF "\"$service\"" <<<"$found" || return 1
  done
}

within_a_minute "Prometheus gets the numbers of all seven services" all_services_answer
within_a_minute "Loki has the log line of a paid order" finds_a_paid_order_in_the_logs
within_a_minute "The trace $trace of this order goes through all seven services" trace_has_every_service
