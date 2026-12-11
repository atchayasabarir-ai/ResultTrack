#!/usr/bin/env bash
# Monitoring: appends one metrics line to logs/metrics.csv and flags problems
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
CSV="$LOG_DIR/metrics.csv"
[ -f "$CSV" ] || echo "timestamp,jar_bytes,jar_sha256,pipeline_errors,pipeline_warnings,last_result,prod_health,prod_app_errors,prod_app_warnings,backups" > "$CSV"
LAST=$(ls -t "$LOG_DIR"/deploy-*.log 2>/dev/null | head -n 1)
SIZE=$( [ -f "$JAR" ] && wc -c < "$JAR" || echo 0 )
SHA=$( [ -f "$JAR" ] && sha256sum "$JAR" | cut -d' ' -f1 || echo none )
ERR=0; WARN=0; RES="none"
if [ -n "$LAST" ]; then
  ERR=$(grep -c '\[ERROR\]' "$LAST"); WARN=$(grep -c '\[WARN\]' "$LAST")
  RES=$(grep -o 'RESULT: [A-Z]*' "$LAST" | tail -n 1 | cut -d' ' -f2); [ -z "$RES" ] && RES="running"
fi
PH="not-deployed"; AE=0; AW=0
if [ -f deploy/production/current.txt ]; then
  PH=$(RESULTTRACK_DATA_DIR=deploy/production/data RESULTTRACK_LOG_DIR=deploy/production/logs java -jar "$(cat deploy/production/current.txt)" --health >/dev/null 2>&1 && echo OK || echo FAILED)
  if [ -f deploy/production/logs/app.log ]; then
    AE=$(grep -c '\[ERROR\]' deploy/production/logs/app.log); AW=$(grep -c '\[WARN\]' deploy/production/logs/app.log)
  fi
fi
NB=$(ls "$BACKUP_DIR"/resulttrack-*.tar.gz 2>/dev/null | wc -l | tr -d ' ')
echo "$(date '+%Y-%m-%d %H:%M:%S'),$SIZE,$SHA,$ERR,$WARN,$RES,$PH,$AE,$AW,$NB" >> "$CSV"
log INFO "METRICS jar_bytes=$SIZE prod_health=$PH prod_app_errors=$AE prod_app_warnings=$AW backups=$NB last_result=$RES"
[ "$PH" = "FAILED" ] && log ERROR "ALERT: production health check failed - run: bash ops/release-rollback.sh"
[ "$AE" -gt 0 ] && log WARN "ALERT: $AE error line(s) in production app.log - inspect: grep '\[ERROR\]' deploy/production/logs/app.log"
exit 0
