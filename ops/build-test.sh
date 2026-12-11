#!/usr/bin/env bash
# Runs the project's existing build and test scripts (auto-detected in scripts/)
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"
BUILD=$(find_script 'build*.sh' '*build*.sh' '*package*.sh')
TEST=$(find_script 'test*.sh' '*test*.sh')
[ -z "$BUILD" ] && [ -z "$TEST" ] && { log ERROR "No build/test script found in scripts/"; exit 1; }
if [ -n "$BUILD" ]; then log INFO "Running build: $BUILD"; bash "$BUILD" 2>&1 | tee -a "$LOG_FILE"; [ "${PIPESTATUS[0]}" -eq 0 ] || { log ERROR "Build failed"; exit 1; }; fi
if [ -n "$TEST" ] && [ "$TEST" != "$BUILD" ]; then log INFO "Running tests: $TEST"; bash "$TEST" 2>&1 | tee -a "$LOG_FILE"; [ "${PIPESTATUS[0]}" -eq 0 ] || { log ERROR "Tests failed"; exit 1; }; fi
log INFO "Build and tests PASSED"
