#!/usr/bin/env bash
# The shop in a local Kubernetes cluster:
#   up       create the cluster and start everything
#   deploy   bring new code or new settings into the running cluster
#   render   print what deploy would send
#   down     delete the cluster and all its data
set -euo pipefail

cd "$(dirname "$0")/.."

FILES=deploy/kubernetes
GENERATED=$FILES/local/generated
SERVICES=(api-gateway catalog-service cart-service inventory-service order-service payment-service notification-service)

# Always this cluster, whatever other cluster kubectl points to.
in_cluster() {
  kubectl --context kind-shop "$@"
}

# Each image gets its own id as its version. So only a service that changed is replaced.
version_of() {
  local id
  id=$(docker image inspect --format '{{.Id}}' "ecommerce-$1:latest")
  echo "${id:7:12}"
}

secret() {
  local name=$1 namespace=$2 variable
  shift 2
  for variable in "$@"; do
    printf '%s=%s\n' "$variable" "${!variable:?is missing in .env}"
  done > "$GENERATED/$name.env"
  printf '  - {name: %s, namespace: %s, envs: [%s.env]}\n' "$name" "$namespace" "$name"
}

generate() {
  set -a
  source .env
  set +a
  export KC_BOOTSTRAP_ADMIN_PASSWORD=$KEYCLOAK_ADMIN_PASSWORD
  mkdir -p "$GENERATED"
  {
    echo "# Written by scripts/kubernetes.sh from .env. Not for git."
    echo "apiVersion: kustomize.config.k8s.io/v1alpha1"
    echo "kind: Component"
    echo "secretGenerator:"
    secret catalog-service-passwords shop CATALOG_DB_PASSWORD
    secret inventory-service-passwords shop INVENTORY_DB_PASSWORD
    secret order-service-passwords shop ORDERS_DB_PASSWORD
    secret payment-service-passwords shop PAYMENTS_DB_PASSWORD PAYMENT_PROVIDER_KEY
    secret notification-service-passwords shop NOTIFICATIONS_DB_PASSWORD
    secret database-passwords shop-backing POSTGRES_PASSWORD CATALOG_DB_PASSWORD INVENTORY_DB_PASSWORD \
      ORDERS_DB_PASSWORD PAYMENTS_DB_PASSWORD NOTIFICATIONS_DB_PASSWORD
    secret login-passwords shop-backing KC_BOOTSTRAP_ADMIN_PASSWORD SHOP_USER_PASSWORD \
      SMOKE_CUSTOMER_SECRET SMOKE_ADMIN_SECRET STOREFRONT_LOGIN_SECRET
    secret provider-key shop-backing PAYMENT_PROVIDER_KEY
    echo "images:"
    local service version
    for service in "${SERVICES[@]}"; do
      version=$(version_of "$service")
      echo "  - {name: $service, newName: ecommerce-$service, newTag: \"$version\"}"
    done
  } > "$GENERATED/kustomization.yaml"
}

load_images() {
  local service image images=()
  for service in "${SERVICES[@]}"; do
    image=ecommerce-$service:$(version_of "$service")
    docker tag "ecommerce-$service:latest" "$image"
    images+=("$image")
  done
  kind load docker-image --name shop --nodes shop-worker,shop-worker2 "${images[@]}"
}

render() {
  generate
  kubectl kustomize "$FILES/local"
}

deploy() {
  load_images
  render | in_cluster apply -f -
  local kind_and_name
  for namespace in shop-backing shop; do
    for kind_and_name in $(in_cluster get statefulsets,deployments -n $namespace -o name); do
      in_cluster rollout status -n $namespace "$kind_and_name" --timeout=10m
    done
  done
}

up() {
  if [[ -n $(docker compose ps --quiet) ]]; then
    echo "The shop runs in Compose and uses the same ports. Stop it first: docker compose stop"
    exit 1
  fi
  kind create cluster --config $FILES/cluster.yaml --wait 3m
  in_cluster apply -k $FILES/local/metrics-server
  deploy
}

case ${1:-} in
  up | deploy | render) "$1" ;;
  down) kind delete cluster --name shop ;;
  *) sed -n '2,6s/^# //p' "$0"; exit 1 ;;
esac
