#!/usr/bin/env bash
# Calls every endpoint of the running system and stops at the first wrong answer.
set -euo pipefail

CATALOG_URL=${CATALOG_URL:-http://localhost:8081}
SKU="SMOKE-$(date +%s)"
BODY=$(mktemp)
trap 'rm -f "$BODY"' EXIT

expect() {
  local expected=$1 method=$2 path=$3 json=${4:-}
  local actual
  actual=$(curl -sS -o "$BODY" -w '%{http_code}' -X "$method" "$CATALOG_URL$path" \
    -H 'Content-Type: application/json' ${json:+--data "$json"})
  if [[ $actual != "$expected" ]]; then
    printf 'FAIL  %s %s: expected %s, got %s\n%s\n' "$method" "$path" "$expected" "$actual" "$(cat "$BODY")"
    exit 1
  fi
  printf 'ok    %s %s -> %s\n' "$method" "$path" "$actual"
}

product() {
  printf '{%s, "name": "Desk lamp", "description": "Warm light", "price": {"amount": %s, "currency": "USD"}, "category": "home"}' "$1" "$2"
}

expect 200 GET /actuator/health/readiness
expect 200 GET /api/v1/categories
expect 201 POST /api/v1/products "$(product "\"sku\": \"$SKU\"" 19.99)"
id=$(sed -E 's/.*"id":"([^"]+)".*/\1/' "$BODY")
expect 409 POST /api/v1/products "$(product "\"sku\": \"$SKU\"" 19.99)"
expect 400 POST /api/v1/products "$(product "\"sku\": \"$SKU-2\"" -1)"
expect 200 GET "/api/v1/products/$id"
expect 200 GET "/api/v1/products?category=home&size=5"
expect 200 PUT "/api/v1/products/$id" "$(product '"version": 0' 24.50)"
expect 409 PUT "/api/v1/products/$id" "$(product '"version": 0' 19.99)"
expect 204 DELETE "/api/v1/products/$id"
expect 404 GET "/api/v1/products/$id"

echo "All checks passed"
