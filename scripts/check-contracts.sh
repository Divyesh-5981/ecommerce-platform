#!/usr/bin/env bash
# The tests write the contracts new. Fails if the result is not what was committed.
set -euo pipefail

cd "$(dirname "$0")/.."
git add --intent-to-add contracts
if ! git diff --exit-code -- contracts; then
  echo "FAIL  a contract has changed. Check who uses it, then commit the new file."
  exit 1
fi
echo "ok    the contracts are unchanged"
