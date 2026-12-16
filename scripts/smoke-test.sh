#!/usr/bin/env bash
# Walks through the running system and stops at the first wrong answer.
set -euo pipefail

CATALOG=${CATALOG_URL:-http://localhost:8081}
CART=${CART_URL:-http://localhost:8082}
SKU="SMOKE-$(date +%s)"
CUSTOMER="smoke-$(date +%s)"
BODY=$(mktemp)
trap 'rm -f "$BODY"' EXIT

expect() {
  local expected=$1 method=$2 url=$3 json=${4:-}
  local actual
  actual=$(curl -sS -o "$BODY" -w '%{http_code}' -X "$method" "$url" \
    -H 'Content-Type: application/json' -H "X-Customer-Id: $CUSTOMER" ${json:+--data "$json"})
  if [[ $actual != "$expected" ]]; then
    printf 'FAIL  %s %s: expected %s, got %s\n%s\n' "$method" "$url" "$expected" "$actual" "$(cat "$BODY")"
    exit 1
  fi
  printf 'ok    %s %s -> %s\n' "$method" "$url" "$actual"
}

expect_body() {
  if ! grep -qF "$1" "$BODY"; then
    printf 'FAIL  the answer does not contain %s\n%s\n' "$1" "$(cat "$BODY")"
    exit 1
  fi
}

product() {
  printf '{%s, "name": "Desk lamp", "description": "Warm light", "price": {"amount": %s, "currency": "USD"}, "category": "home"}' "$1" "$2"
}

echo "Catalog"
expect 200 GET "$CATALOG/api/v1/categories"
expect 201 POST "$CATALOG/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"
id=$(sed -E 's/.*"id":"([^"]+)".*/\1/' "$BODY")
expect 409 POST "$CATALOG/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"
expect 400 POST "$CATALOG/api/v1/products" "$(product "\"sku\": \"$SKU-2\"" -1)"
expect 200 GET "$CATALOG/api/v1/products/$id"
expect 200 GET "$CATALOG/api/v1/products?category=home&size=5"
expect 200 PUT "$CATALOG/api/v1/products/$id" "$(product '"version": 0' 24.50)"
expect 409 PUT "$CATALOG/api/v1/products/$id" "$(product '"version": 0' 19.99)"
expect 200 GET "$CATALOG/api/v1/products/$id"
expect_body '"amount":24.50'

echo "Cart"
expect 204 PUT "$CART/api/v1/cart/items/$id" '{"quantity": 2}'
expect 404 PUT "$CART/api/v1/cart/items/00000000-0000-0000-0000-000000000000" '{"quantity": 1}'
expect 200 GET "$CART/api/v1/cart"
expect_body '"totals":[{"amount":49.00,"currency":"USD"}]'
expect 204 DELETE "$CATALOG/api/v1/products/$id"
expect 404 GET "$CATALOG/api/v1/products/$id"
expect 200 GET "$CART/api/v1/cart"
expect_body '"availability":"NOT_FOR_SALE"'
expect 204 DELETE "$CART/api/v1/cart"

echo "All checks passed"
