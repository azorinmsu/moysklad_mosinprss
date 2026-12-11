#!/usr/bin/env bash
# Resolves a HotSpot JDK 21 and the laboratory root. Source this file.
if [[ -n "${JAVA_HOME:-}" ]] && "${JAVA_HOME}/bin/java" -version 2>&1 | grep -q 'version "21'; then
  :
else
  JAVA_HOME=""
  if [[ -d "${HOME}/.sdkman/candidates/java" ]]; then
    for candidate in "${HOME}/.sdkman/candidates/java"/21*; do
      if [[ -x "${candidate}/bin/java" ]]; then
        JAVA_HOME="${candidate}"
        break
      fi
    done
  fi
  if [[ -z "${JAVA_HOME}" ]] && command -v java >/dev/null 2>&1; then
    if java -version 2>&1 | grep -q 'version "21'; then
      JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"
    fi
  fi
  if [[ -z "${JAVA_HOME}" ]]; then
    echo "JDK 21 HotSpot was not found. Install it and export JAVA_HOME." >&2
    return 1 2>/dev/null || exit 1
  fi
fi
export JAVA_HOME
export PATH="${JAVA_HOME}/bin:${PATH}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export LAB_ROOT="${ROOT}"
cd "${LAB_ROOT}"
