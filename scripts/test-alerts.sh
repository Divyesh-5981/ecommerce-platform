#!/usr/bin/env bash
# Checks the settings of Prometheus and Alertmanager, and plays made-up numbers against the alerts.
set -euo pipefail

cd "$(dirname "$0")/.."
export MSYS_NO_PATHCONV=1 # Git Bash on Windows would change the paths below.

docker compose run --rm --no-deps -T --entrypoint promtool prometheus check config /etc/prometheus/prometheus.yaml
docker compose run --rm --no-deps -T --entrypoint promtool prometheus test rules /etc/prometheus/alerts-test.yaml
docker compose run --rm --no-deps -T --entrypoint amtool alertmanager check-config /etc/alertmanager/alertmanager.yaml
