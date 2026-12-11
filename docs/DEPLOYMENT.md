# Deployment and Production Runbook

Environments are separate folders created by the scripts: `deploy/staging` and `deploy/production`
(each with its own `data/` and `logs/`). There is no cloud server; the process is the same one used on a real host.

## One-command release
```
bash ops/pipeline.sh
```
| Stage | What runs | Fails when |
|-------|-----------|-----------|
| 1 Security hardening check | `ops/security-check.sh` | hard-coded credential, key/.env file, command-execution API |
| 2 Dependency documentation | `ops/deps-report.sh` -> `docs/DEPENDENCIES.md` | never blocks |
| 3 Backup | `ops/backup.sh` -> `backups/resulttrack-<time>.tar.gz` (newest 5 kept) | archive cannot be created |
| 4 Build and test | `scripts/build.sh`, `scripts/test.sh` | compile error or any failing test |
| 5 Staging deploy | `scripts/deploy-staging.sh`: copy JAR, `--health`, `--demo`, record checksum | health or demo fails |
| 6 Final testing in staging | `ops/smoke.sh`: jar contents, manifest, runtime, real `--health` run | any check fails |
| 7 Production deploy | `scripts/deploy-production.sh`: only the exact JAR verified in staging, new immutable release, pointer switch, health check | not verified / checksum differs / health fails |
| 8 Monitoring | `ops/monitor.sh` -> `logs/metrics.csv` | never blocks (raises ALERT lines) |

Any failure from stage 1-7 stops the pipeline, restores the backup (`ops/rollback.sh`) and ends the log with `RESULT: FAILED`.

## Objective coverage (Yuva Intern Task 5, items 1-11)
| # | Objective | Implementation | Evidence |
|---|-----------|----------------|----------|
| 1 | Get the application live | Stage 7 production release | `logs/deploy-*.log` ends `RESULT: SUCCESS`; `bash scripts/run.sh prod` |
| 2 | Optimised, security hardened, dependencies documented | Single runnable JAR; bulk-save optimisation; `ops/security-check.sh`; `docs/SECURITY.md`; generated `docs/DEPENDENCIES.md` | `PASS:` lines in log; `logs/benchmark.csv` |
| 3 | Production environment: servers, databases, infrastructure, security, monitoring, backup | `deploy/production` (releases, data, logs); CSV data store instead of a DB server; `ops/backup.sh`; `ops/monitor.sh` | `backups/`, `logs/metrics.csv` |
| 4 | Deployment pipeline automating dev -> production | `ops/pipeline.sh` (8 ordered, fail-fast stages) | `logs/deploy-*.log` |
| 5 | Deploy to staging first (replica of production) | `scripts/deploy-staging.sh` uses the same JAR, same env-variable mechanism and same folder layout | log "STAGE 5/8" |
| 6 | Final testing in staging | Stage 6 smoke check + 57-test suite in stage 4 | log "STAGE 6/8"; `docs/TEST-REPORT.md` |
| 7 | Deploy to production when everything checks out | Production script refuses to run unless staging verified the identical checksum | "PRODUCTION BLOCKED" message when staging is skipped |
| 8 | Monitor performance and logs | Metrics line per release: size, hash, errors, warnings, health, application errors, backup count | `logs/metrics.csv`, `logs/benchmark.csv` |
| 9 | Read logs, understand metrics, find problems | One log format `date [LEVEL] message` for pipeline and application; commands below | `docs/DEBUGGING.md` |
| 10 | Handle deployment issues, roll back, fix | Automatic rollback; `ops/release-rollback.sh`; `ops/failure-drill.sh` | `logs/drill-*.log`, "ROLLED BACK" lines |
| 11 | Complete lifecycle, code to production support | write -> test -> package -> back up -> stage -> verify -> release -> monitor -> roll back | whole pipeline log |

## Reading the logs
```
grep '\[ERROR\]' logs/deploy-*.log                       # failures
grep '\[WARN\]'  logs/deploy-*.log                       # warnings
grep 'STAGE\|RESULT' logs/deploy-*.log                   # which stages ran and the outcome
cat logs/metrics.csv                                     # release history (one line per run)
grep '\[WARN\]\|\[ERROR\]' deploy/production/logs/app.log   # application problems (e.g. corrupt data lines)
```
Metric meanings: `prod_health` (OK/FAILED health run of the live release), `prod_app_errors`/`prod_app_warnings`
(counts in the live application log), `backups` (archives available for rollback), `last_result` (SUCCESS/FAILED).

## Handling a bad release
```
bash ops/release-rollback.sh          # fastest: point production at the previous release and health-check it
bash ops/rollback.sh                  # restore dist/, data/ and production from the newest backup
bash ops/failure-drill.sh             # rehearse: inject a failure, prove detection and rollback
```
After a rollback: read the log, fix, run `bash scripts/test.sh`, then run the pipeline again.

## Limitations
- Staging and production are local folders; no remote host, TLS, firewall or alerting service.
- Monitoring is file-based (metrics CSV and log counts); it is not a live dashboard.
- The pipeline is started manually; it is not triggered by a push.
