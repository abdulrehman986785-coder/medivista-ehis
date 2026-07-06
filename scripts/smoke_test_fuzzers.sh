#!/usr/bin/env bash
set -euo pipefail
SRC="$(cd "$(dirname "$0")/.." && pwd)"
OUT="${SRC}/_fuzz_out"
RUNS="${1:-20}"

targets=(
  PatientSnapshotFeedFuzzer
  AuditTrailReplayFuzzer
  ClinicalReconciliationFuzzer
  ClinicalRateArchiveFuzzer
  ClinicalPagePackFuzzer
  ClinicalSheetDeltaFuzzer
  ClinicalXmlArchiveFuzzer
  ClinicalNotifyPipelineFuzzer
  ParserFacadeFuzzer
  AuditLogReplayFuzzer
)

for t in "${targets[@]}"; do
  launcher="${OUT}/${t}"
  if [ ! -x "$launcher" ]; then
    echo "FAIL ${t}: launcher missing"
    exit 1
  fi
  echo "==> ${t} -runs=${RUNS}"
  "$launcher" "-runs=${RUNS}"
  echo "OK ${t}"
done

echo "All sample harness smoke tests passed."
