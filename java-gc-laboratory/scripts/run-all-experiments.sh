#!/usr/bin/env bash
# Smoke pass over every task. The full matrix is refused unless ALLOW_FULL=1.
set -euo pipefail
source "$(dirname "$0")/env.sh"
profile="${1:-smoke}"
if [[ "${profile}" == "full" || "${profile}" == "soak" ]] && [[ "${ALLOW_FULL:-0}" != "1" ]]; then
  echo "Refusing ${profile}. Set ALLOW_FULL=1 to continue. A normal build does not run the long matrix." >&2
  exit 2
fi
for task in 01 02 03 04 05 06 07 08 09 10; do
  ./scripts/run-experiment.sh --task "${task}" --gc g1 --heap 256m --profile "${profile}"
done
