#!/usr/bin/env bash
set -euo pipefail
export SRC="$(cd "$(dirname "$0")/.." && pwd)"
export OUT="${SRC}/_fuzz_out"
export WORK="${SRC}/_fuzz_work"
export MAVEN_OPTS="${MAVEN_OPTS:--Xmx512m -XX:+UseSerialGC}"
export PATH="${TEMP:-/tmp}/apache-maven-3.9.6/bin:$PATH"
rm -rf "$WORK"
mkdir -p "$OUT" "$WORK"
bash "${SRC}/.clusterfuzzlite/build.sh"
