# Architecture and Design Decisions

## Components
```
 Main (CLI: menu, --health, --demo, --benchmark)
   |
   v
 StudentService  -- business rules, duplicates, not-found, topper, autosave/bulk mode
   |        \
   v         v
 StudentRepository      Student (model: total, percentage, grade, pass/fail)
 (CSV file, atomic save)         |
   |                              v
   v                        Validator (whitelist rules)      AppLogger (logs/app.log)
 data/students.csv          ResultTrackException (typed errors)
```
Data flow for "set marks": Main reads input -> Service finds the student (`StudentNotFoundException`)
-> Student.setMarks validates subject and marks (`ValidationException`) -> Service saves via Repository
(temp file, then atomic move) -> AppLogger records the action.

## Design decisions, alternatives and trade-offs
| # | Decision | Alternatives considered | Why / trade-off |
|---|----------|------------------------|-----------------|
| D1 | Core Java, no frameworks or libraries | Spring Boot, Maven + JUnit | Nothing to download or patch; the JAR runs anywhere with a JRE and the attack surface is the JDK only. Cost: no build-tool conveniences, no coverage tooling. |
| D2 | Layered packages (model, service, repo, util) | Single class | Each layer is testable on its own (tests TC-001..031 need no files; TC-046..052 exercise storage). |
| D3 | CSV file storage, atomic write (temp file + move) | Database server (MySQL/SQLite), serialization | No server to deploy or back up separately; a crash cannot leave a half-written file (TC-051). Cost: no concurrent multi-user access, whole file is rewritten on each save (see D7). |
| D4 | Whitelist validation (regex + numeric range) | Blacklisting bad characters | Rejects anything not explicitly allowed; also guarantees `, ; :` never reach the CSV (TC-010, TC-016, TC-017). |
| D5 | Typed unchecked exceptions (`ResultTrackException.*`) | Checked exceptions, error codes | Callers and tests can assert the exact failure type; the menu catches one base type and shows a clean message. |
| D6 | Configuration from environment variables | Config file in the JAR, hard-coded paths | Same artefact in dev, staging and production; only `RESULTTRACK_DATA_DIR` / `RESULTTRACK_LOG_DIR` differ (Twelve-Factor "config"). |
| D7 | Save on every change by default; optional bulk mode (`setAutoSave(false)` + `flush()`) | Always bulk, background writer | Default favours durability. Measured trade-off: repeated whole-file rewrites grow with student count, so bulk mode exists for imports (see PERFORMANCE.md). |
| D8 | Custom dependency-free test runner that records input/expected/actual | JUnit 5 | Works offline with only the JDK and produces the evidence table directly. Cost: no mocking, no IDE test integration, no coverage numbers. |
| D9 | Bash scripts for the pipeline | GitHub Actions / Jenkins | Runs on the developer's machine with the tools already installed; every stage is visible and reproducible. Cost: not triggered automatically on push. |
| D10 | Immutable release folders + `current.txt` / `previous.txt` pointers | Overwriting one folder | Rollback is a pointer change (`ops/release-rollback.sh`), data and logs live outside releases and survive upgrades. |

## Edge cases handled (with the test that proves each)
| Situation | Behaviour | Test |
|-----------|-----------|------|
| Empty / null / malformed id or name | `ValidationException`, nothing stored | TC-005..007, 011, 012 |
| Boundary values (id length 3/12, name 50/51, marks 0/100/-1/101) | Exact boundary accepted, one beyond rejected | TC-001..004, 013, 014, 018..021 |
| Duplicate submission (also differing only by case) | `DuplicateStudentException` | TC-033, 034 |
| Missing record | `StudentNotFoundException` | TC-035, 038, 040, 041 |
| No marks yet / no students | grade `N/A`, result `NO MARKS`, topper empty | TC-029, 030, 044, 045 |
| High average but one failed subject | Overall FAIL, grade F | TC-027, 028 |
| Data directory missing | Created automatically | TC-047 |
| Corrupt or out-of-range line in the data file | Line skipped and logged as WARN, rest loads | TC-048, 049 |
| Unwritable storage location | `StorageException` / health check fails with exit code 1 | TC-052, 056 |
| Non-numeric marks typed in the menu | `ValidationException` message, no crash | `Main.readInt` |
| End of input (Ctrl+Z / Ctrl+D) in the menu | Clean exit | `Main.interactive` |

## Known limitations
- Single-user console tool: two processes writing the same data directory would overwrite each other (last write wins).
- No authentication or roles; access control is the operating system's file permissions.
- Staging and production are local folders, not remote servers.
