#!/usr/bin/env bash
# Release to PRODUCTION (deploy/production). Only the exact artefact verified in staging may go live.
# Layout: releases/<version-timestamp>/ (immutable), data/ and logs/ (persist across releases),
# current.txt / previous.txt (pointers; used for fast rollback)
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"
need java
[ -s "$JAR" ] || { echo "PRODUCTION FAILED: jar not built"; exit 1; }
[ -f deploy/staging/.verified ] || { echo "PRODUCTION BLOCKED: staging has not verified this build"; exit 1; }
[ "$(cut -d' ' -f1 deploy/staging/.verified)" = "$(sha256sum "$JAR" | cut -d' ' -f1)" ] || { echo "PRODUCTION BLOCKED: jar differs from the one verified in staging"; exit 1; }

P=deploy/production; REL="$P/releases/$VERSION-$(date +%Y%m%d%H%M%S)"
mkdir -p "$REL" "$P/data" "$P/logs"
cp "$JAR" "$REL/"
[ -f "$P/current.txt" ] && cp "$P/current.txt" "$P/previous.txt"
echo "$REL/resulttrack-$VERSION.jar" > "$P/current.txt"

export RESULTTRACK_DATA_DIR="$P/data" RESULTTRACK_LOG_DIR="$P/logs"
if ! java -jar "$REL/resulttrack-$VERSION.jar" "${RESULTTRACK_HEALTH_FLAG:---health}"; then
  echo "PRODUCTION FAILED: health check on new release - reverting pointer"
  if [ -f "$P/previous.txt" ]; then cp "$P/previous.txt" "$P/current.txt"; else rm -f "$P/current.txt"; fi
  rm -rf "$REL"; exit 1
fi
# keep the 3 newest releases
ls -1dt "$P"/releases/*/ 2>/dev/null | tail -n +4 | while read -r old; do rm -rf "$old"; done
echo "PRODUCTION OK: $(cat "$P/current.txt")"
