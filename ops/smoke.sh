#!/usr/bin/env bash
# Smoke check of the release artefact: contents, manifest, runtime and a real health run
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
FAIL=0
[ -s "$JAR" ] && log INFO "PASS: $JAR exists" || { log ERROR "FAIL: jar missing or empty"; exit 1; }
if command -v jar >/dev/null 2>&1; then LIST=$(jar tf "$JAR" 2>/dev/null | tr -d '\r')
elif command -v unzip >/dev/null 2>&1; then LIST=$(unzip -Z1 "$JAR" 2>/dev/null | tr -d '\r')
else LIST=""; log WARN "No jar/unzip tool - content check skipped"; fi
if [ -n "$LIST" ]; then
  echo "$LIST" | grep -q 'META-INF/MANIFEST.MF' && log INFO "PASS: manifest present" || { log ERROR "FAIL: manifest missing"; FAIL=1; }
  N=$(echo "$LIST" | grep -c '\.class$'); [ "$N" -gt 0 ] && log INFO "PASS: $N class files in jar" || { log ERROR "FAIL: no classes in jar"; FAIL=1; }
fi
if command -v java >/dev/null 2>&1; then
  OUT=$(RESULTTRACK_DATA_DIR=out/smoke-data RESULTTRACK_LOG_DIR=out/smoke-logs java -jar "$JAR" --health 2>&1) \
    && log INFO "PASS: $OUT" || { log ERROR "FAIL: health run: $OUT"; FAIL=1; }
else log ERROR "FAIL: Java not found"; FAIL=1; fi
log INFO "SHA-256: $(sha256sum "$JAR" | cut -d' ' -f1)"
exit $FAIL
