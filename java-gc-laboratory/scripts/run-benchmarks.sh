#!/usr/bin/env bash
# JMH smoke. Full forks stay in the benchmark sources and are not the default.
# Usage: ./scripts/run-benchmarks.sh --task 05
set -euo pipefail
source "$(dirname "$0")/env.sh"
task="05"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --task) task="$2"; shift 2 ;;
    *) echo "unknown argument $1" >&2; exit 2 ;;
  esac
done
task="$(printf '%02d' "$((10#${task}))")"
./mvnw -pl benchmarks -am package -DskipTests
jar="$(find benchmarks/target -name 'benchmarks.jar' | head -n 1)"
if [[ -z "${jar}" ]]; then
  echo "benchmarks.jar was not produced" >&2
  exit 1
fi
out="results/task-${task}/jmh-$(date +%Y%m%dT%H%M%S)"
mkdir -p "${out}"
# One short fork so the command is usable during development. -prof gc is required by the lab.
java -jar "${jar}" -f 1 -wi 1 -i 1 -t 1 -prof gc -rf json -rff "${out}/benchmark-result.json" \
  -Djmh.ignoreLock=true \
  $(case "${task}" in
      05) echo "OrderMappingBenchmark|BoxingBenchmark|StringConcatenationBenchmark|CollectionAllocationBenchmark|StreamPipelineBenchmark|BigDecimalBenchmark|FileProcessingBenchmark" ;;
      06) echo "RecursiveTraversalBenchmark|IterativeTraversalBenchmark|EscapeAnalysisBenchmark|ScalarReplacementBenchmark" ;;
      *) echo "." ;;
    esac)
echo "JMH JSON: ${out}/benchmark-result.json"
