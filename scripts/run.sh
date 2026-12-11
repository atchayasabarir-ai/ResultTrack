#!/usr/bin/env bash
# Start the interactive application.  Usage: bash scripts/run.sh [dev|prod]   (default: dev)
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"; need java
case "${1:-dev}" in
  dev)  [ -s "$JAR" ] || { echo "Build first: bash scripts/build.sh"; exit 1; }
        RESULTTRACK_DATA_DIR=data RESULTTRACK_LOG_DIR=logs java -jar "$JAR" ;;
  prod) [ -f deploy/production/current.txt ] || { echo "Nothing deployed: bash ops/pipeline.sh"; exit 1; }
        RESULTTRACK_DATA_DIR=deploy/production/data RESULTTRACK_LOG_DIR=deploy/production/logs java -jar "$(cat deploy/production/current.txt)" ;;
  *) echo "Usage: bash scripts/run.sh [dev|prod]"; exit 2 ;;
esac
