#!/usr/bin/env bash
# Shared settings for all scripts/*.sh (sourced, not run directly)
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="1.0.0"
JAR="$ROOT/dist/resulttrack-$VERSION.jar"
# Java uses ';' as classpath separator on Windows (Git Bash) and ':' elsewhere
case "$(uname -s)" in MINGW*|MSYS*|CYGWIN*) SEP=';' ;; *) SEP=':' ;; esac
need() {
  command -v "$1" >/dev/null 2>&1 || { echo "ERROR: '$1' not found on PATH. Install JDK 17 and reopen the terminal." >&2; exit 1; }
}
