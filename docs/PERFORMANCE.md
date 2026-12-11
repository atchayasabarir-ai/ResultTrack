# Performance Evaluation

## Method
`bash scripts/benchmark.sh` (JAR flag `--benchmark`) adds 1,000 students, each with one subject mark, in two ways:
1. **Save per change** (default behaviour: every add / set-marks rewrites the data file).
2. **Bulk mode** (`setAutoSave(false)`, one `flush()` at the end).
Each run appends a line to `logs/benchmark.csv`: students, both timings in milliseconds, speed-up, heap used (MB), Java version, OS.
Run it three times and report the median from *your* machine. Timings depend on disk, OS and antivirus (OneDrive folders are slower).

## Optimisation implemented
Bulk mode removes repeated whole-file rewrites (see DBG-03). Before = save per change, after = bulk mode: both measured in the same run.

## Other measures available
| Measure | Where |
|---------|-------|
| Pipeline duration (seconds) | last lines of `logs/deploy-*.log` |
| Artefact size (bytes) | `logs/metrics.csv` column `jar_bytes` |
| Heap used during benchmark | `logs/benchmark.csv` column `heap_mb` |
| Startup + health-check time | time `java -jar dist/resulttrack-1.0.0.jar --health` |

## Not measured
Load testing with concurrent users, network latency (no network code) and database query time (no database).
