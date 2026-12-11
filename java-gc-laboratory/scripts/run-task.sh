#!/usr/bin/env bash
# Runs the automated tests of one laboratory task.
# Usage: ./scripts/run-task.sh 07 [--profile smoke|development|full]
set -euo pipefail
source "$(dirname "$0")/env.sh"

task=""
profile="development"
while [[ $# -gt 0 ]]; do
  case "$1" in
    --profile) profile="$2"; shift 2 ;;
    --profile=*) profile="${1#*=}"; shift ;;
    *) task="$1"; shift ;;
  esac
done
if [[ -z "${task}" ]]; then
  echo "usage: $0 <01-10> [--profile smoke|development|full]" >&2
  exit 2
fi
task="$(printf '%02d' "$((10#${task}))")"

if [[ "${profile}" == "full" && "${ALLOW_FULL:-0}" != "1" ]]; then
  echo "The full profile is not part of the default run." >&2
  echo "Re-run with ALLOW_FULL=1 ./scripts/run-task.sh ${task} --profile full" >&2
  exit 2
fi

excluded="student"
if [[ "${profile}" != "full" ]]; then
  excluded="student,slow"
fi

case "${task}" in
  01) tests="StrongReferenceTest,WeakReferenceExperimentTest,SoftReferenceExperimentTest,PhantomReferenceExperimentTest,ReferenceQueueTest,ReachabilityFenceTest,ObjectLifecycleExperimentTest,ObjectPromotionExperimentTest" ;;
  02) tests="PauseMonitorTest,PauseHistogramTest,GcLogParserTest,SafepointLogParserTest,StopTheWorldExperimentTest,RequestLatencyCorrelationTest,NonGcPauseExperimentTest" ;;
  03) tests="GarbageCollectorAvailabilityTest,GarbageCollectorConfigurationTest,ExperimentConfigurationConsistencyTest,GcMetricsExtractionTest,ExperimentResultAggregationTest" ;;
  04) tests="HeapConfigurationTest,HeapPressureExperimentTest,HeapExhaustionExperimentTest,ReportMemoryUsageTest,HumongousAllocationExperimentTest" ;;
  05) tests="OrderProcessingCorrectnessTest,AllocationHotspotExperimentTest,StringProcessingTest,BoxingExperimentTest,CollectionAllocationTest,LargeFileProcessingTest" ;;
  06) tests="CategoryTraversalCorrectnessTest,RecursiveTraversalExperimentTest,StackSizeExperimentTest,EscapeAnalysisExperimentTest,ThreadStackMemoryExperimentTest,VirtualThreadComparisonTest" ;;
  07) tests="UnboundedCacheLeakReproductionTest,BoundedCacheTest,TtlCacheTest,WeakHashMapExperimentTest,WeakHashMapBackReferenceLeakTest,CacheComparisonTest,SoftReferenceCacheExperimentTest,WeakReferenceCacheExperimentTest" ;;
  08) tests="ThreadLocalRetentionReproductionTest,ThreadLocalStaleEntryExperimentTest" ;;
  09) tests="DirectMemoryLeakReproductionTest,DirectMemoryExhaustionExperimentTest,ClassLoaderLeakReproductionTest,MetaspaceGrowthExperimentTest,ClassUnloadingExperimentTest,ThreadLeakReproductionTest,NativeMemoryTrackingTest" ;;
  10) tests="ProductionWorkloadReproductionTest,ProductionBusinessLogicTest" ;;
  *) echo "unknown task ${task}" >&2; exit 2 ;;
esac

echo "Task ${task}, profile ${profile}. Acceptance tests stay on -Pacceptance and fail until the task is solved."
./mvnw -pl experiments -am test \
  -Dsurefire.failIfNoSpecifiedTests=false \
  -Dsurefire.groups= \
  -Dsurefire.excludedGroups="${excluded}" \
  -Dtest="${tests}"
