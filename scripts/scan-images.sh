#!/usr/bin/env bash
# Fails if an image we build has a serious weakness that a newer version already fixes.
set -euo pipefail

cd "$(dirname "$0")/.."
export MSYS_NO_PATHCONV=1 # Git Bash on Windows would change the paths below.

# The digest names the exact content. A tag can be moved to something else.
SCANNER=anchore/grype:v0.122.1@sha256:661583704a253c0448ed63998b5ea2cd9d5a76ee71eedc4aed439b8ce3e93a1c

# The scanner reads a file. Access to Docker itself would give it the whole machine.
mkdir -p target
trap 'rm -f target/image.tar' EXIT

scan() {
  docker save --output target/image.tar "$1"
  docker run --rm --volume ./target/image.tar:/image.tar:ro --volume grype-database:/database \
    --env GRYPE_DB_CACHE_DIR=/database "$SCANNER" docker-archive:/image.tar --only-fixed --fail-on high
}

weak=0
for image in ${*:-$(docker compose config --images | grep '^ecommerce-')}; do
  echo "Scanning $image"
  scan "$image" || weak=1
done
exit $weak
