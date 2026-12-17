#!/usr/bin/env bash
# Sends requests all the time while the local cluster gets new copies of the services and loses a
# machine on purpose. No customer may notice.
set -euo pipefail

SHOP=${SHOP_URL:-http://127.0.0.1:8000}
ANSWERS=$(mktemp)
NODE=shop-worker2

in_cluster() {
  kubectl --context kind-shop "$@"
}

finish() {
  [[ -z ${CUSTOMER:-} ]] || kill "$CUSTOMER" 2> /dev/null || true
  in_cluster uncordon $NODE > /dev/null
  rm -f "$ANSWERS"
}
trap finish EXIT

# 20 requests a second, which is below the limit for one address. Each needs a new connection.
curl -s --rate 20/s --max-time 10 -H 'Connection: close' -o /dev/null -w '%{http_code}\n' \
  "$SHOP/api/v1/products?request=[1-100000]" > "$ANSWERS" &
CUSTOMER=$!

for service in api-gateway catalog-service cart-service order-service; do
  in_cluster rollout restart -n shop "deployment/$service" > /dev/null
  in_cluster rollout status -n shop "deployment/$service" --timeout=5m > /dev/null
  echo "ok    $service has new copies"
done

in_cluster drain $NODE --ignore-daemonsets --delete-emptydir-data --timeout=5m > /dev/null 2>&1
echo "ok    $NODE is empty"

kill "$CUSTOMER"
wait "$CUSTOMER" 2> /dev/null || true
CUSTOMER=

total=$(wc -l < "$ANSWERS")
failed=$(grep -cv '^200$' "$ANSWERS" || true)
if ((total < 500 || failed > 0)); then
  echo "FAIL  $failed of $total requests failed:"
  sort "$ANSWERS" | uniq -c
  exit 1
fi
echo "ok    all $total requests were answered"
