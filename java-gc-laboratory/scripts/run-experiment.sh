#!/usr/bin/env bash
# Runs one isolated JVM experiment and stores machine-readable artifacts.
# Usage: ./scripts/run-experiment.sh --task 07 --gc g1 --heap 512m --profile development
set -euo pipefail
source "$(dirname "$0")/env.sh"

task="01"
gc="g1"
heap="512m"
profile="development"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --task) task="$2"; shift 2 ;;
    --gc) gc="$2"; shift 2 ;;
    --heap) heap="$2"; shift 2 ;;
    --profile) profile="$2"; shift 2 ;;
    *) echo "unknown argument $1" >&2; exit 2 ;;
  esac
done
task="$(printf '%02d' "$((10#${task}))")"
if [[ "${profile}" == "full" || "${profile}" == "soak" ]] && [[ "${ALLOW_FULL:-0}" != "1" ]]; then
  echo "Refusing profile ${profile}. Set ALLOW_FULL=1 to run it. The default build does not execute the long matrix." >&2
  exit 2
fi

case "${gc}" in
  serial) gc_flags=(-XX:+UseSerialGC) ;;
  parallel) gc_flags=(-XX:+UseParallelGC) ;;
  g1) gc_flags=(-XX:+UseG1GC) ;;
  zgc) gc_flags=(-XX:+UseZGC -XX:-ZGenerational) ;;
  zgc-generational) gc_flags=(-XX:+UseZGC -XX:+ZGenerational) ;;
  shenandoah) gc_flags=(-XX:+UseShenandoahGC) ;;
  *) echo "unsupported collector ${gc}" >&2; exit 2 ;;
esac

case "${task}" in
  01) cmd=(soft-refs high) ;;
  02) cmd=(pause-pressure) ;;
  03) cmd=(gc-probe) ;;
  04) cmd=(heap-probe) ;;
  05) cmd=(pause-pressure) ;;
  06) cmd=(stack-depth) ;;
  07) cmd=(gc-probe) ;;
  08) cmd=(threadlocal-stale); extra_flags=(--add-opens java.base/java.lang=ALL-UNNAMED) ;;
  09) cmd=(nmt); extra_flags=(-XX:NativeMemoryTracking=summary) ;;
  10) cmd=(pause-pressure) ;;
  *) echo "unknown task ${task}" >&2; exit 2 ;;
esac
extra_flags=("${extra_flags[@]:-}")

experiment_id="${profile}-${gc}-${heap}-$(date +%Y%m%dT%H%M%S)"
out="${LAB_ROOT}/results/task-${task}/${experiment_id}"
mkdir -p "${out}/charts"
./mvnw -pl experiments -am package -DskipTests -q

classpath_file="$(mktemp)"
./mvnw -pl experiments -am -q dependency:build-classpath -DincludeScope=compile -Dmdep.outputFile="${classpath_file}"
classpath="${LAB_ROOT}/experiments/target/classes:${LAB_ROOT}/test-support/target/classes:$(cat "${classpath_file}")"
rm -f "${classpath_file}"

cat > "${out}/jvm-arguments.txt" <<EOF
-Xms${heap} -Xmx${heap}
${gc_flags[*]}
${extra_flags[*]:-}
-Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint:file=${out}/gc.log:time,uptime,level,tags:filecount=1,filesize=5M
EOF
cat > "${out}/environment.json" <<EOF
{
  "java": "$(java -version 2>&1 | head -n 1)",
  "os": "$(uname -srm)",
  "cpus": $(nproc),
  "profile": "${profile}",
  "task": "${task}",
  "garbageCollector": "${gc}",
  "heap": "${heap}"
}
EOF
cat > "${out}/metadata.json" <<EOF
{
  "task": "${task}",
  "experimentId": "${experiment_id}",
  "profile": "${profile}",
  "garbageCollector": "${gc}",
  "heap": "${heap}",
  "command": "${cmd[*]}"
}
EOF

set +e
java \
  -Xms"${heap}" -Xmx"${heap}" \
  "${gc_flags[@]}" \
  ${extra_flags[*]:-} \
  -Xlog:gc*,gc+age=trace,gc+ref=debug,safepoint:file="${out}/gc.log":time,uptime,level,tags:filecount=1,filesize=5M \
  -cp "${classpath}" \
  dev.gclab.launcher.ExperimentMain "${cmd[@]}" \
  > "${out}/application.log" 2> "${out}/stderr.log"
status=$?
set -e
python3 - "${out}" "${status}" <<'PY'
import json, sys
from pathlib import Path
out = Path(sys.argv[1])
status = int(sys.argv[2])
text = (out / "application.log").read_text(errors="replace")
line = next((item for item in text.splitlines() if item.startswith("EXPERIMENT_JSON ")), None)
payload = json.loads(line[len("EXPERIMENT_JSON "):]) if line else {"status": "FAIL", "note": "no EXPERIMENT_JSON line", "exitCode": status}
(out / "experiment-result.json").write_text(json.dumps(payload, indent=2) + "\n")
print(payload.get("status"), "exit", status)
PY
echo "Artifacts: ${out}"
