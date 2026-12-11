#!/usr/bin/env bash
# Performance benchmark (per-change saving vs bulk saving). Appends to logs/benchmark.csv
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"; need java
[ -s "$JAR" ] || { echo "Build first: bash scripts/build.sh"; exit 1; }
RESULTTRACK_LOG_DIR=logs java -jar "$JAR" --benchmark
