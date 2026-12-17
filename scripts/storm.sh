#!/usr/bin/env bash
# The hardest test: customers order nonstop for two minutes while services, Kafka and Postgres are
# killed in turn. Then orders, stock, payments and emails must match. Needs JDK 25 and a running shop.
#   ./scripts/storm.sh [seconds, below 240]
set -euo pipefail

cd "$(dirname "$0")/.."

with_storm_settings() {
  docker compose --progress quiet -f compose.yaml -f tests/end-to-end/storm.compose.yaml "$@"
}

back_to_normal() {
  docker compose --progress quiet up --detach --wait
}
trap back_to_normal EXIT

with_storm_settings up --detach --wait
./mvnw -B -ntp verify -pl tests/end-to-end -DskipITs=false -Dit.test=OrderStorm "-Dstorm.seconds=${1:-120}"
