#!/usr/bin/env bash
# Fast rollback: point production back to the previous release (no archive needed)
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"; P=deploy/production
[ -f "$P/previous.txt" ] || { log ERROR "No previous release recorded"; exit 1; }
PREV=$(cat "$P/previous.txt"); [ -s "$PREV" ] || { log ERROR "Previous release file missing: $PREV"; exit 1; }
cp "$P/current.txt" "$P/previous.tmp"; cp "$P/previous.txt" "$P/current.txt"; mv "$P/previous.tmp" "$P/previous.txt"
if RESULTTRACK_DATA_DIR="$P/data" RESULTTRACK_LOG_DIR="$P/logs" java -jar "$PREV" --health; then log INFO "Production now serves $PREV (rollback verified)"
else log ERROR "Rolled-back release failed its health check"; exit 1; fi
