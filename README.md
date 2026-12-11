# Student Result Management System (ResultTrack) - Task 5: Deployment and Production

A core-Java (JDK 17, no third-party libraries) console application for recording students' subject marks and
computing total, percentage, grade and pass/fail, delivered with a complete build -> test -> staging -> production
release process (backup, monitoring, logging, rollback).

## Requirements
- JDK 17 or newer (`javac`, `jar`, `java` on PATH)
- Git Bash (Windows) or any bash shell
- VS Code is optional (open this folder and use the integrated Git Bash terminal)

## Quick start (run in Git Bash from this folder)
```
bash scripts/build.sh          # compile + package dist/resulttrack-1.0.0.jar
bash scripts/test.sh           # 57 automated tests -> logs/test-report.csv, docs/TEST-REPORT.md
bash scripts/run.sh            # start the interactive application (dev data in ./data)
bash ops/pipeline.sh           # full release: security, backup, build+test, staging, smoke, production, monitor
bash scripts/run.sh prod       # run the application that the pipeline released
```

## Project layout
| Path | Purpose |
|------|---------|
| `src/main/java/com/yuvaintern/resulttrack/` | Application: `model`, `service`, `repo`, `util` packages and `Main` |
| `src/test/java/com/yuvaintern/resulttrack/` | `TestRunner` - 57 test cases with input / expected / actual recorded |
| `scripts/` | build, test, run, benchmark, deploy-staging, deploy-production |
| `ops/` | pipeline, security-check, deps-report, backup, rollback, release-rollback, smoke, monitor, failure-drill |
| `docs/` | Architecture, Deployment runbook, Security, Testing, Debugging log, Performance, References |
| `logs/` | Pipeline logs, metrics and test/benchmark evidence (created when you run things) |

## Command-line flags of the JAR
`--version`, `--health` (production health check), `--demo` (sample data), `--benchmark` (performance measurement).
Configuration is via environment variables `RESULTTRACK_DATA_DIR` and `RESULTTRACK_LOG_DIR`.

## Documentation
[Architecture](docs/ARCHITECTURE.md) | [Deployment](docs/DEPLOYMENT.md) | [Security](docs/SECURITY.md) |
[Testing](docs/TESTING.md) | [Debugging log](docs/DEBUGGING.md) | [Performance](docs/PERFORMANCE.md) | [References](docs/REFERENCES.md)
