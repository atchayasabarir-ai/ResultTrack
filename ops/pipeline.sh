#!/usr/bin/env bash
# Deployment pipeline: security -> deps -> backup -> build+test -> staging -> smoke -> production -> monitor
# Any failure triggers automatic rollback.  Usage: bash ops/pipeline.sh
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
LOG_FILE="$LOG_DIR/deploy-$(date +%Y%m%d-%H%M%S).log"; export LOG_FILE
START=$(date +%s); BACKUP_FILE=""
stage() { log INFO "=== STAGE $1 ==="; }
die() {
  log ERROR "$1"
  if [ -n "$BACKUP_FILE" ]; then log ERROR "Rolling back"; bash ops/rollback.sh "$BACKUP_FILE"; fi
  log ERROR "RESULT: FAILED"; exit 1
}
run() { "$@" 2>&1 | tee -a "$LOG_FILE"; return "${PIPESTATUS[0]}"; }

STAGING=$(find_script '*staging*.sh' '*stage*.sh') || die "Staging script not found in scripts/"
PROD=$(find_script '*prod*.sh') || die "Production script not found in scripts/"
log INFO "Using staging script: $STAGING"; log INFO "Using production script: $PROD"

stage "1/8 Security hardening check";  bash ops/security-check.sh || die "Security check failed"
stage "2/8 Dependency documentation";  bash ops/deps-report.sh
stage "3/8 Backup current release";    BACKUP_FILE=$(bash ops/backup.sh) || die "Backup failed"
stage "4/8 Build and test";            bash ops/build-test.sh || die "Build/test failed"
stage "5/8 Deploy to STAGING";         run bash "$STAGING" || die "Staging deployment failed"
stage "6/8 Final testing in staging";  bash ops/smoke.sh || die "Staging smoke check failed"
stage "7/8 Deploy to PRODUCTION";      run bash "$PROD" || die "Production deployment failed"
stage "8/8 Post-deploy monitoring";    bash ops/monitor.sh
log INFO "Pipeline duration: $(( $(date +%s) - START )) seconds"
log INFO "RESULT: SUCCESS"
