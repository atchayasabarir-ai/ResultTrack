#!/usr/bin/env bash
# Restore dist/, data/ and deploy/production from a backup archive.
# Usage: bash ops/rollback.sh [backup-file]   (default: newest backup)
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
FILE="${1:-$(ls -t "$BACKUP_DIR"/resulttrack-*.tar.gz 2>/dev/null | head -n 1)}"
if [ -z "$FILE" ] || [ ! -f "$FILE" ]; then log WARN "No backup available - nothing to roll back to"; exit 0; fi
rm -rf dist deploy/production
tar -xzf "$FILE" || { log ERROR "Rollback failed"; exit 1; }
log INFO "ROLLED BACK to $FILE"
if [ -s "$JAR" ]; then bash "$ROOT/ops/smoke.sh" && log INFO "Rollback verified by smoke check"; fi
