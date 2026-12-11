#!/usr/bin/env bash
# Deploy the built JAR to the STAGING environment (deploy/staging) and verify it there
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"
need java
[ -s "$JAR" ] || { echo "STAGING FAILED: $JAR not found - run scripts/build.sh first"; exit 1; }
S=deploy/staging
rm -rf "$S/app" "$S/.verified"; mkdir -p "$S/app" "$S/data" "$S/logs"
cp "$JAR" "$S/app/"
export RESULTTRACK_DATA_DIR="$S/data" RESULTTRACK_LOG_DIR="$S/logs"
echo "[staging] health check"; java -jar "$S/app/resulttrack-$VERSION.jar" --health || { echo "STAGING FAILED: health check"; exit 1; }
echo "[staging] demo workflow"; java -jar "$S/app/resulttrack-$VERSION.jar" --demo || { echo "STAGING FAILED: demo workflow"; exit 1; }
echo "$(sha256sum "$JAR" | cut -d' ' -f1) $(date '+%Y-%m-%d %H:%M:%S')" > "$S/.verified"
echo "STAGING OK: artefact verified (checksum recorded in $S/.verified)"
