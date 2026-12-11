#!/usr/bin/env bash
# Checks that every teacher patch applies to the baseline and runs its tests in a temporary worktree.
set -euo pipefail
source "$(dirname "$0")/env.sh"
report="${LAB_ROOT}/teacher/reference-results/patch-verification.md"
mkdir -p "$(dirname "${report}")"
{
  echo "# Patch verification"
  echo
  echo "Generated: $(date -Iseconds)"
  echo
} > "${report}"

if ! git -C "${LAB_ROOT}" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "git repository is required for worktree verification" | tee -a "${report}"
  exit 1
fi

fail=0
for id in 01 02 03 04 05 06 07 08 09 10; do
  patch="teacher/solutions/task-${id}.patch"
  echo "## task-${id}" | tee -a "${report}"
  if git -C "${LAB_ROOT}" apply --check "${patch}"; then
    echo "- git apply --check: OK" | tee -a "${report}"
  else
    echo "- git apply --check: FAIL" | tee -a "${report}"
    fail=1
    continue
  fi
  work="$(mktemp -d)"
  git -C "${LAB_ROOT}" worktree add --detach "${work}" HEAD >/dev/null
  if git -C "${work}" apply "${patch}"; then
    echo "- apply in worktree: OK" | tee -a "${report}"
  else
    echo "- apply in worktree: FAIL" | tee -a "${report}"
    git -C "${LAB_ROOT}" worktree remove --force "${work}" || true
    fail=1
    continue
  fi
  set +e
  (cd "${work}" && ./mvnw -pl experiments -am test \
      -Dsurefire.failIfNoSpecifiedTests=false \
      -Dsurefire.groups= \
      -Dsurefire.excludedGroups=reproduction,acceptance,jvm-experiment,slow,performance \
      -Dtest="StudentTask${id}Test")
  code=$?
  set -e
  if [[ ${code} -eq 0 ]]; then
    echo "- StudentTask${id}Test: PASS" | tee -a "${report}"
  else
    echo "- StudentTask${id}Test: FAIL (exit ${code})" | tee -a "${report}"
    fail=1
  fi
  git -C "${LAB_ROOT}" worktree remove --force "${work}" || true
done
if [[ ${fail} -ne 0 ]]; then
  echo "One or more patches failed. See ${report}" >&2
  exit 1
fi
echo "All patches verified. Report: ${report}"
