#!/usr/bin/env bash
# Shared helpers for all ops scripts (ResultTrack Task 5)
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOG_DIR="$ROOT/logs"; BACKUP_DIR="$ROOT/backups"
mkdir -p "$LOG_DIR" "$BACKUP_DIR"
JAR="$ROOT/dist/resulttrack-1.0.0.jar"
LOG_FILE="${LOG_FILE:-$LOG_DIR/ops.log}"
export LOG_FILE

log() { local lvl="$1"; shift; echo "$(date '+%Y-%m-%d %H:%M:%S') [$lvl] $*" | tee -a "$LOG_FILE" >&2; }

# find_script <glob> [<glob>...] : prints first matching file in scripts/
find_script() {
  local p f
  for p in "$@"; do
    for f in "$ROOT"/scripts/$p; do
      [ -f "$f" ] && { echo "$f"; return 0; }
    done
  done
  return 1
}
