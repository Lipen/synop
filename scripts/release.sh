#!/bin/sh
set -eu

cd "$(dirname "$0")/.."

branch="$(git rev-parse --abbrev-ref HEAD)"
[ "$branch" = "master" ] || { echo "release: run from master, got '$branch'" >&2; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "release: working tree is dirty" >&2; exit 1; }

git push origin master
gh workflow run release.yml --ref master
echo "dispatched Release workflow for v$(tr -d '[:space:]' < VERSION)"
