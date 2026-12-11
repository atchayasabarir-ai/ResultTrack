# Testing

Approach follows NASA Software Engineering Handbook guidance: test the software against its requirements (SWE-066),
document test inputs, expected and actual results (SWE-065), evaluate and record the results (SWE-068) and re-run
tests after changes (SWE-191, regression).

## Running
```
bash scripts/test.sh          # prints "Tests run: N, Passed: P, Failed: F"; exit code 1 if any test fails
```
Each run regenerates `logs/test-report.csv` and `docs/TEST-REPORT.md` with the real input / expected / actual / status of every test.

## Levels covered
| Level | Test IDs | What is checked |
|-------|----------|-----------------|
| Unit | TC-001..031 | Validator, Student calculations, grading |
| Boundary-value | TC-001..004, 013, 014, 018..021, 024..027 | id length 3/12, name 50/51, marks 0/100/-1/101, 90% grade boundary, pass mark 35/34 |
| Negative | TC-002, 005..007, 010..012, 016, 017, 020, 021, 033..035, 038, 039, 041, 048, 049, 052, 056 | invalid, duplicate, missing, corrupt and unwritable cases |
| Functional | TC-032, 036, 037, 040, 042, 043, 053 | add, get, update, delete, list, topper, bulk mode |
| Integration | TC-046..052 | service + repository + real files in a temp folder |
| System | TC-054..057 | end-to-end workflow, health check pass/fail, demo run |
| Regression | TC-057 and every pipeline run | the whole suite runs again in stage 4 of every release |
| Deployment / smoke | `ops/smoke.sh`, stage 6 | JAR contents, manifest, real `--health` run |
| Failure handling | `ops/failure-drill.sh` | detection, pointer revert, rollback |
| Performance | `scripts/benchmark.sh` | see PERFORMANCE.md |

Not performed: user-acceptance testing with real users, concurrency testing, load testing beyond the 1,000-record benchmark.
Add them to the report only if you actually carry them out.

## Evidence to capture for the report (take these screenshots yourself)
1. Terminal after `bash scripts/test.sh` showing `Tests run: 57, Passed: 57, Failed: 0`.
2. `docs/TEST-REPORT.md` opened in VS Code.
3. Terminal after `bash ops/pipeline.sh` showing all 8 stages and `RESULT: SUCCESS`.
4. `bash ops/failure-drill.sh` output showing `DRILL PASS` lines and `ROLLED BACK`.
5. `logs/metrics.csv` and `logs/benchmark.csv`.
