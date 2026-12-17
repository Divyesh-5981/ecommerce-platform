#!/usr/bin/env bash
# Tries what must be impossible in the local cluster, and some of what must work. A missing rule
# causes no error anywhere, so only trying shows it.
set -euo pipefail

failed=0

in_shop() {
  kubectl --context kind-shop --namespace shop "$@"
}

report() {
  local expected=$1 actual=$2 what=$3
  if [[ $actual == "$expected" ]]; then
    printf 'ok    %-6s %s\n' "$actual" "$what"
  else
    printf 'FAIL  %-6s %s: expected %s\n' "$actual" "$what" "$expected"
    failed=1
  fi
}

# The images have no curl, but bash can open a connection by itself.
connect() {
  local expected=$1 from=$2 host=$3 port=$4 namespace=${5:-shop} actual=closed
  if kubectl --context kind-shop --namespace "$namespace" exec "deploy/$from" -- timeout 3 bash -c "exec 3<>/dev/tcp/$host/$port" 2> /dev/null; then
    actual=open
  fi
  report "$expected" "$actual" "$from to $host:$port"
}

echo "What the shop needs"
connect open api-gateway order-service 8084
connect open order-service cart-service 8082
connect open cart-service catalog-service 8081
connect open payment-service payment-provider.shop-backing 8080
connect open notification-service mailbox.shop-backing 1025
connect open order-service postgres.shop-backing 5432
connect open keycloak mailbox 1025 shop-backing

echo "What nobody needs"
connect closed catalog-service order-service 8084
connect closed notification-service payment-service 8085
connect closed cart-service inventory-service 8083
# Straight to the copy, because the name of the service does not lead to this port anyway.
metrics_of_catalog=$(in_shop get pod --selector app=catalog-service -o jsonpath='{.items[0].status.podIP}')
connect closed api-gateway "$metrics_of_catalog" 9081
connect closed api-gateway postgres.shop-backing 5432
connect closed order-service payment-provider.shop-backing 8080
connect closed order-service cart-store.shop-backing 6379
connect closed catalog-service kafka.shop-backing 19092
connect closed order-service 1.1.1.1 443
connect closed order-service kubernetes.default 443
connect closed keycloak postgres 5432 shop-backing

echo "Each service knows only its own passwords"
passwords_of() {
  local names
  names=$(in_shop exec "deploy/$1" -- bash -c 'compgen -e | grep -E "PASSWORD|SECRET|_KEY$" | LC_ALL=C sort | paste -sd,')
  echo "${names:-none}"
}
report none "$(passwords_of api-gateway)" "api-gateway"
report "ORDERS_DB_PASSWORD" "$(passwords_of order-service)" "order-service"
report "PAYMENTS_DB_PASSWORD,PAYMENT_PROVIDER_KEY" "$(passwords_of payment-service)" "payment-service"

echo "No service has rights that it does not need"
for service in api-gateway catalog-service cart-service inventory-service order-service payment-service notification-service; do
  report 10001 "$(in_shop exec "deploy/$service" -- id -u)" "user of $service"
done
report no "$(in_shop exec deploy/order-service -- bash -c '[[ -e /var/run/secrets/kubernetes.io ]] && echo yes || echo no')" "key for Kubernetes"
report no "$(in_shop exec deploy/order-service -- bash -c 'touch /application/x 2> /dev/null && echo yes || echo no')" "writing next to the program"

refused=no
if ! in_shop run rootless-test --image=busybox --dry-run=server > /dev/null 2>&1; then
  refused=yes
fi
report yes "$refused" "a container that may run as root is refused"

exit $failed
