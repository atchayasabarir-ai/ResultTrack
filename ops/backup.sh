#!/usr/bin/env bash
# Backup strategy: timestamped archive of dist/, data/ and deploy/production; keeps the newest 5
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
ITEMS=""
for d in dist data deploy/production; do [ -d "$d" ] && ITEMS="$ITEMS $d"; done
if [ -z "$ITEMS" ]; then log WARN "Nothing to back up yet (first deployment)"; exit 0; fi
FILE="$BACKUP_DIR/resulttrack-$(date +%Y%m%d-%H%M%S).tar.gz"
tar -czf "$FILE" $ITEMS || { log ERROR "Backup failed"; exit 1; }
log INFO "Backup created: $FILE ($(wc -c < "$FILE") bytes)"
ls -t "$BACKUP_DIR"/resulttrack-*.tar.gz 2>/dev/null | tail -n +6 | while read -r old; do rm -f "$old"; log INFO "Removed old backup $old"; done
echo "$FILE"
