#!/usr/bin/env bash
# Usage: ./scripts/collect-native-memory.sh <pid> [output.txt]
# The target JVM must have been started with -XX:NativeMemoryTracking=summary or detail.
set -euo pipefail
source "$(dirname "$0")/env.sh"
pid="${1:?pid}"
output="${2:-results/native-memory.txt}"
mkdir -p "$(dirname "${output}")"
{
  echo "# baseline"
  jcmd "${pid}" VM.native_memory baseline
  echo "# summary.diff"
  jcmd "${pid}" VM.native_memory summary.diff
  echo "# classloader_stats"
  jcmd "${pid}" VM.classloader_stats
  echo "# Thread.print"
  jcmd "${pid}" Thread.print
} > "${output}"
echo "Native memory report: ${output}"
echo "NMT does not cover every native allocation. Reserved, committed and RSS are different quantities."
