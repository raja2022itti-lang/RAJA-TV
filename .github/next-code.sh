#!/usr/bin/env bash
# Prints the next version number (1.0.N): higher than every published release and this run's number,
# so normal builds and rollbacks never reuse a number and each one installs as an update.
set -euo pipefail
last=$(gh release list --repo raja2022itti-lang/-Download --limit 200 --json tagName -q '.[].tagName' \
  | grep -E '^v1\.0\.[0-9]+$' | sed 's/^v1\.0\.//' | sort -n | tail -n 1 || true)
n=${GITHUB_RUN_NUMBER:-1}
if [ -n "$last" ] && [ "$last" -ge "$n" ]; then n=$((last + 1)); fi
echo "$n"
