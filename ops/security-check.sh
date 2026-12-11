#!/usr/bin/env bash
# Pre-deployment security hardening checks (static, repeatable)
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"; FAIL=0
log INFO "Security check started"

# 1. Hard-coded credentials in source
HITS=$(grep -rniE --include=*.java '(password|passwd|secret|api[_-]?key|token)[a-z_]*[[:space:]]*=[[:space:]]*"[^"]+"' src 2>/dev/null)
if [ -n "$HITS" ]; then log ERROR "Possible hard-coded credentials:"; echo "$HITS" | tee -a "$LOG_FILE" >&2; FAIL=1
else log INFO "PASS: no hard-coded credentials pattern found in src/"; fi

# 1b. Command-execution / reflection APIs (injection risk) must not be used
EXE=$(grep -rnE --include=*.java 'Runtime\.getRuntime\(\)\.exec|ProcessBuilder|Class\.forName' src/main 2>/dev/null)
if [ -n "$EXE" ]; then log ERROR "Command-execution API used in src/main:"; echo "$EXE" | tee -a "$LOG_FILE" >&2; FAIL=1
else log INFO "PASS: no command-execution or reflection APIs in src/main"; fi

# 2. Sensitive files must not be in the project
SENS=$(find . -path ./.git -prune -o \( -name '.env' -o -name '*.pem' -o -name '*.key' -o -name '*.p12' \) -print 2>/dev/null)
if [ -n "$SENS" ]; then log ERROR "Sensitive files found: $SENS"; FAIL=1
else log INFO "PASS: no .env / key / certificate files present"; fi

# 3. Backups must not be committed
if [ -f .gitignore ] && grep -q '^backups/' .gitignore; then log INFO "PASS: backups/ is git-ignored"
else log WARN "backups/ is not in .gitignore (add the line: backups/)"; fi

# 4. Build artefact exists and is non-empty
if [ -s "$JAR" ]; then log INFO "PASS: release artefact present ($(wc -c < "$JAR") bytes)"
else log WARN "Release artefact not built yet (expected before build stage)"; fi

[ $FAIL -eq 0 ] && log INFO "Security check PASSED" || log ERROR "Security check FAILED"
exit $FAIL
