#!/usr/bin/env bash
# Usage: ./scripts/collect-jfr.sh <pid> <seconds> [output.jfr]
set -euo pipefail
source "$(dirname "$0")/env.sh"
pid="${1:?pid}"
seconds="${2:-30}"
output="${3:-results/recording.jfr}"
mkdir -p "$(dirname "${output}")"
name="lab-$$"
jcmd "${pid}" JFR.start name="${name}" settings=profile dumponexit=true filename="${output}"
sleep "${seconds}"
jcmd "${pid}" JFR.dump name="${name}" filename="${output}" || true
jcmd "${pid}" JFR.stop name="${name}" || true
echo "JFR: ${output}"
