#!/usr/bin/env bash
# Compares the screenshots in the same Linux image as the pipeline, so they match pixel for pixel.
# Usage: pnpm visual            compare
#        pnpm visual --update-snapshots   save new screenshots after a wanted change
set -euo pipefail
cd "$(dirname "$0")/.."

image=mcr.microsoft.com/playwright:v1.65.2-noble
# Windows needs its own form of the path for Docker.
here=$(pwd -W 2>/dev/null || pwd)

# Packages and the build stay in volumes, so the Windows ones in this folder are not touched.
MSYS_NO_PATHCONV=1 docker run --rm --ipc=host \
  --volume "$here:/work" \
  --volume oddment-visual-modules:/work/node_modules \
  --volume oddment-visual-build:/work/.next \
  --workdir /work \
  --env CI=1 \
  "$image" \
  bash -c 'npm install --global --silent pnpm@12.29.0 \
    && pnpm install --frozen-lockfile \
    && pnpm build \
    && pnpm exec playwright test --project visual "$@"' visual "$@"
