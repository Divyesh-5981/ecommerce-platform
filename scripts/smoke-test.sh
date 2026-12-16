#!/usr/bin/env bash
# Walks through the running system and stops at the first wrong answer.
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

place_order() {
  KEY="smoke-$SKU-$1"
  expect 202 POST "$SHOP/api/v1/orders" "$(order_for "$2")"
  order=$(sed -E 's/^\{"id":"([^"]+)".*/\1/' "$BODY")
  KEY=
}

order_for() {
  printf '{"expectedTotal": {"amount": 49.00, "currency": "USD"}, "paymentMethod": "%s"}' "$1"
}

log_in() {
  curl -sS --fail "$LOGIN" -d grant_type=client_credentials -d client_id="$1" -d client_secret="$2" \
    | sed -E 's/.*"access_token":"([^"]+)".*/\1/'
}

product() {
  printf '{%s, "name": "Desk lamp", "description": "Warm light", "price": {"amount": %s, "currency": "USD"}, "category": "home"}' "$1" "$2"
}

customer=$(log_in smoke-customer "$SMOKE_CUSTOMER_SECRET")
admin=$(log_in smoke-admin "$SMOKE_ADMIN_SECRET")

echo "Without a login"
TOKEN=
expect 200 GET "$SHOP/docs/catalog"
expect 200 GET "$SHOP/docs/cart"
expect 200 GET "$SHOP/docs/inventory"
expect 200 GET "$SHOP/docs/order"
expect 200 GET "$SHOP/api/v1/products"
expect 401 GET "$SHOP/api/v1/cart"
expect 401 GET "$SHOP/api/v1/orders"
expect 401 POST "$SHOP/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"

echo "As a customer"
TOKEN=$customer
expect 403 POST "$SHOP/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"

echo "Catalog, as an admin"
TOKEN=$admin
expect 200 GET "$SHOP/api/v1/categories"
expect 201 POST "$SHOP/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"
id=$(sed -E 's/.*"id":"([^"]+)".*/\1/' "$BODY")
expect 409 POST "$SHOP/api/v1/products" "$(product "\"sku\": \"$SKU\"" 19.99)"
expect 400 POST "$SHOP/api/v1/products" "$(product "\"sku\": \"$SKU-2\"" -1)"
expect 200 GET "$SHOP/api/v1/products/$id"
expect 200 GET "$SHOP/api/v1/products?category=home&size=5"
expect 200 PUT "$SHOP/api/v1/products/$id" "$(product '"version": 0' 24.50)"
expect 409 PUT "$SHOP/api/v1/products/$id" "$(product '"version": 0' 19.99)"
expect 200 GET "$SHOP/api/v1/products/$id"
expect_body '"amount":24.50'

echo "Cart, as a customer"
TOKEN=$customer
expect 204 DELETE "$SHOP/api/v1/cart"
expect 204 PUT "$SHOP/api/v1/cart/items/$id" '{"quantity": 2}'
expect 404 PUT "$SHOP/api/v1/cart/items/00000000-0000-0000-0000-000000000000" '{"quantity": 1}'
expect 200 GET "$SHOP/api/v1/cart"
expect_body '"totals":[{"amount":49.00,"currency":"USD"}]'

echo "Stock and wrong orders"
expect 403 PUT "$SHOP/api/v1/stock/$id" '{"onHand": 3}'
TOKEN=$admin
expect 200 PUT "$SHOP/api/v1/stock/$id" '{"onHand": 3}'
TOKEN=$customer
KEY="smoke-$SKU-wrong"
expect 409 POST "$SHOP/api/v1/orders" '{"expectedTotal": {"amount": 48.00, "currency": "USD"}, "paymentMethod": "pm_card_visa"}'
expect 400 POST "$SHOP/api/v1/orders" "$(order_for 4242424242424242)"

echo "A refused card gives the stock back and keeps the cart"
place_order refused pm_card_visa_chargeDeclined
expect_soon "$SHOP/api/v1/orders/$order" '"status":"CANCELLED","cancelReason":"PAYMENT_REFUSED"'
expect_soon "$MAILBOX/api/v1/search?query=$order" '"Subject":"Your order is cancelled"'
expect 200 GET "$SHOP/api/v1/cart/items"
expect_body '"quantity":2'
TOKEN=$admin
expect 200 GET "$SHOP/api/v1/stock/$id"
expect_body '"reserved":0,"free":3'

echo "A card that works pays for the order and takes the items out of the cart"
TOKEN=$customer
place_order paid pm_card_visa
first=$order
place_order paid pm_card_visa
[[ $order == "$first" ]] || { echo "FAIL  the same key made a second order"; exit 1; }
expect_soon "$SHOP/api/v1/orders/$order" '"status":"CONFIRMED"'
expect_soon "$SHOP/api/v1/cart/items" '[]'
expect_soon "$MAILBOX/api/v1/search?query=$order" '"Subject":"Your order is confirmed"'

echo "Too little stock cancels the order without a payment"
expect 204 PUT "$SHOP/api/v1/cart/items/$id" '{"quantity": 2}'
place_order too-late pm_card_visa
expect_soon "$SHOP/api/v1/orders/$order" '"status":"CANCELLED","cancelReason":"OUT_OF_STOCK"'
expect 200 GET "$SHOP/api/v1/orders?size=2"
TOKEN=$admin
expect 200 GET "$SHOP/api/v1/stock/$id"
expect_body '"reserved":2,"free":1'

echo "A product that is no longer sold"
expect 204 DELETE "$SHOP/api/v1/products/$id"
TOKEN=$customer
expect 404 GET "$SHOP/api/v1/products/$id"
expect 200 GET "$SHOP/api/v1/cart"
expect_body '"availability":"NOT_FOR_SALE"'
expect 204 DELETE "$SHOP/api/v1/cart"

echo "All checks passed"
