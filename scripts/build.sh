#!/usr/bin/env bash
# Compile main sources and package dist/resulttrack-<version>.jar (runnable JAR)
source "$(dirname "${BASH_SOURCE[0]}")/env.sh"; cd "$ROOT"
need javac; need jar
rm -rf out/main dist; mkdir -p out/main dist
find src/main -name '*.java' > out/main-sources.txt
javac --release 17 -Xlint:all -d out/main @out/main-sources.txt || { echo "BUILD FAILED: compile error"; exit 1; }
jar --create --file "$JAR" --main-class com.yuvaintern.resulttrack.Main -C out/main . || { echo "BUILD FAILED: jar error"; exit 1; }
echo "BUILD OK: $JAR ($(wc -c < "$JAR") bytes)"
