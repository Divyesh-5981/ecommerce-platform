#!/usr/bin/env bash
# Fails if any image we build would run as root.
set -euo pipefail

for image in $(docker compose config --images | grep '^ecommerce-'); do
  user=$(docker image inspect --format '{{.Config.User}}' "$image")
  case ${user%%:*} in
    '' | root | 0)
      echo "FAIL  $image runs as root. Add a USER line to its Dockerfile."
      exit 1
      ;;
    *) echo "ok    $image runs as user $user" ;;
  esac
done
