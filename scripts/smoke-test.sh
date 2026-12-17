#!/usr/bin/env bash
# Answers one question in seconds: is this system up, and can it sell?
# The details are in tests/end-to-end.
set -euo pipefail

cd "$(dirname "$0")/.."
set -a
source .env
set +a

SHOP=${SHOP_URL:-http://127.0.0.1:8000}
LOGIN=${LOGIN_URL:-http://localhost:8180/realms/shop/protocol/openid-connect/token}
MAILBOX=${MAILBOX_URL:-http://127.0.0.1:8025}
SKU="SMOKE-$(date +%s)"
BODY=$(mktemp)
trap 'rm -f "$BODY"' EXIT

expect() {
  local expected=$1 method=$2 url=$3 json=${4:-}
  local actual
  actual=$(curl -sS -o "$BODY" -w '%{http_code}' -X "$method" "$url" \
    -H 'Content-Type: application/json' ${TOKEN:+-H "Authorization: Bearer $TOKEN"} ${KEY:+-H "Idempotency-Key: $KEY"} \
    ${json:+--data "$json"})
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

# Messages need a moment, so we look again until the answer contains the text.
expect_soon() {
  local url=$1 text=$2
  for _ in {1..100}; do
    curl -sS -o "$BODY" "$url" ${TOKEN:+-H "Authorization: Bearer $TOKEN"}
    if grep -qF "$text" "$BODY"; then
      printf 'ok    %s soon has %s\n' "$url" "$text"
      return
    fi
    sleep 0.2
  done
  expect_body "$text"
}

log_in() {
  curl -sS --fail "$LOGIN" -d grant_type=client_credentials -d client_id="$1" -d client_secret="$2" \
    | sed -E 's/.*"access_token":"([^"]+)".*/\1/'
}

customer=$(log_in smoke-customer "$SMOKE_CUSTOMER_SECRET")
admin=$(log_in smoke-admin "$SMOKE_ADMIN_SECRET")

echo "Every service answers through the gateway"
TOKEN=
for service in catalog cart inventory order; do
  expect 200 GET "$SHOP/docs/$service"
done
expect 200 GET "$SHOP/api/v1/products"
expect 401 GET "$SHOP/api/v1/orders"

echo "An admin puts a product on sale"
TOKEN=$admin
expect 201 POST "$SHOP/api/v1/products" "{\"sku\": \"$SKU\", \"name\": \"Desk lamp\", \"description\": \"Warm light\", \"price\": {\"amount\": 24.50, \"currency\": \"USD\"}, \"category\": \"home\"}"
id=$(sed -E 's/.*"id":"([^"]+)".*/\1/' "$BODY")
expect 200 PUT "$SHOP/api/v1/stock/$id" '{"onHand": 2}'

echo "A customer buys it"
TOKEN=$customer
expect 204 DELETE "$SHOP/api/v1/cart"
expect 204 PUT "$SHOP/api/v1/cart/items/$id" '{"quantity": 2}'
KEY=$SKU
expect 202 POST "$SHOP/api/v1/orders" '{"expectedTotal": {"amount": 49.00, "currency": "USD"}, "paymentMethod": "pm_card_visa"}'
KEY=
order=$(sed -E 's/^\{"id":"([^"]+)".*/\1/' "$BODY")
expect_soon "$SHOP/api/v1/orders/$order" '"status":"CONFIRMED"'
expect_soon "$SHOP/api/v1/cart/items" '[]'
expect_soon "$MAILBOX/api/v1/search?query=$order" '"Subject":"Your order is confirmed"'

echo "The product goes off sale again"
TOKEN=$admin
expect 204 DELETE "$SHOP/api/v1/products/$id"

echo "All checks passed"
