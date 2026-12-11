#!/usr/bin/env bash
# Compile and run the full test suite; writes logs/test-report.csv and docs/TEST-REPORT.md
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"
need javac; need java
mkdir -p out/main out/test logs docs
find src/main -name '*.java' > out/main-sources.txt
find src/test -name '*.java' > out/test-sources.txt
javac --release 17 -d out/main @out/main-sources.txt || exit 1
javac --release 17 -cp out/main -d out/test @out/test-sources.txt || exit 1
RESULTTRACK_LOG_DIR=out/test-logs java -cp "out/main${SEP}out/test" com.yuvaintern.resulttrack.TestRunner | grep -E '^(Tests run|FAILED)'
exit "${PIPESTATUS[0]}"
