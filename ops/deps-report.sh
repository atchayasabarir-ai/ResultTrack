#!/usr/bin/env bash
# Generates docs/DEPENDENCIES.md from the real environment and source code
source "$(dirname "${BASH_SOURCE[0]}")/common.sh"
cd "$ROOT"; mkdir -p docs; OUT=docs/DEPENDENCIES.md
{
echo "# Dependencies (auto-generated $(date '+%Y-%m-%d %H:%M:%S'))"
echo; echo "## Runtime and tooling"
echo '```'
java -version 2>&1 | head -n 1
(command -v javac >/dev/null 2>&1 && javac -version 2>&1) | head -n 1
git --version 2>&1 | head -n 1
bash --version 2>&1 | head -n 1
echo '```'
echo; echo "## Packages imported by the source code (count of import lines)"
echo '```'
grep -rhE --include=*.java '^import ' src 2>/dev/null | sed -E 's/^import (static )?//; s/;.*//' \
  | awk -F. '{print $1"."$2}' | sort | uniq -c | sort -rn
echo '```'
echo; echo "## Third-party library files (lib/)"
if ls lib/*.jar >/dev/null 2>&1; then ls -1 lib/*.jar | sed 's/^/- /'; else echo "None found - the project uses only the Java standard library plus any test framework imported above."; fi
echo; echo "## Release artefact"
[ -f "$JAR" ] && echo "- dist/resulttrack-1.0.0.jar, SHA-256: $(sha256sum "$JAR" | cut -d' ' -f1)" || echo "- not built yet"
} > "$OUT"
log INFO "Dependency report written to $OUT"
