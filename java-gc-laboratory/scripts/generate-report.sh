#!/usr/bin/env bash
# Usage: ./scripts/generate-report.sh --task 07
set -euo pipefail
source "$(dirname "$0")/env.sh"
task="01"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --task) task="$2"; shift 2 ;;
    *) echo "unknown argument $1" >&2; exit 2 ;;
  esac
done
task="$(printf '%02d' "$((10#${task}))")"
python3 -m pip install --user -q -r analysis/requirements.txt
python3 analysis/plot_results.py --task "${task}" --results "${LAB_ROOT}/results"
echo "Report directory: ${LAB_ROOT}/results/task-${task}"
