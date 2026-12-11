#!/usr/bin/env bash
# Failure drill: injects a production health-check failure and proves the pipeline
# detects it, reverts the release pointer and rolls back from backup.
# Run AFTER at least one successful 'bash ops/pipeline.sh'.
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
[ -f deploy/production/current.txt ] || { echo "Run a successful pipeline first: bash ops/pipeline.sh"; exit 1; }
BEFORE=$(cat deploy/production/current.txt)
LOG_FILE="$LOG_DIR/drill-$(date +%Y%m%d-%H%M%S).log"; export LOG_FILE
log INFO "DRILL: injecting fault (production health check will fail)"
RESULTTRACK_HEALTH_FLAG=--unknown bash ops/pipeline.sh
RC=$?
AFTER=$(cat deploy/production/current.txt 2>/dev/null)
[ "$RC" -ne 0 ] && log INFO "DRILL PASS: pipeline failed as expected (exit $RC)" || { log ERROR "DRILL FAIL: pipeline should have failed"; exit 1; }
[ "$BEFORE" = "$AFTER" ] && log INFO "DRILL PASS: production still serves $AFTER" || { log ERROR "DRILL FAIL: production pointer changed ($BEFORE -> $AFTER)"; exit 1; }
bash ops/smoke.sh && log INFO "DRILL PASS: system healthy after rollback"
