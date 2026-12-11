#!/usr/bin/env bash
# Usage: ./scripts/collect-heap-dump.sh <pid> [output.hprof]
set -euo pipefail
source "$(dirname "$0")/env.sh"
pid="${1:?pid}"
output="${2:-results/heap.hprof}"
mkdir -p "$(dirname "${output}")"
jcmd "${pid}" GC.heap_dump "${output}"
echo "Heap dump: ${output}"
