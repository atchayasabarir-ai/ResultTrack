# Debugging Log

Format: issue, observed behaviour, investigation, root cause, correction, re-test. Add your own entries as you meet real problems.

## DBG-01 - Test failure TC-054 (test defect, not an application defect)
- **Observed:** first full run reported `Tests run: 57, Passed: 56, Failed: 1`; `FAILED TC-054 End-to-end workflow expected=[S001 PASS A 90.00] actual=[S001 PASS A+ 90.00]`.
- **Investigation:** compared with the grading rule in `Student.grade()` (`percentage >= 90` -> `A+`) and with boundary test TC-024 (average exactly 90 -> `A+`, passing). Marks 92 and 88 give exactly 90.00 %.
- **Root cause:** the expected value written in TC-054 was wrong; the application followed the specified rule.
- **Correction:** changed the expectation to `A+`.
- **Re-test:** `bash scripts/test.sh` -> `Tests run: 57, Passed: 57, Failed: 0`.
- **Lesson:** derive expected results from the written rule, not from memory; boundary tests (TC-024/025) already pinned the rule.

## DBG-02 - Spurious tool error written into generated dependency report
- **Observed:** `docs/DEPENDENCIES.md` contained the text `javac: command not found` on a machine with a JRE but no JDK.
- **Investigation:** `ops/deps-report.sh` captured stderr of a missing command.
- **Root cause:** the `javac -version` call was not guarded.
- **Correction:** wrapped in `command -v javac && javac -version`.
- **Re-test:** report regenerated; no error text.

## DBG-03 - Design finding: save-on-every-change does not scale (performance)
- **Observed:** `scripts/benchmark.sh` shows per-change saving taking orders of magnitude longer than one bulk save for 1,000 records (your numbers: `logs/benchmark.csv`).
- **Root cause:** every change rewrites the whole CSV, so total work grows with the square of the record count.
- **Correction:** added bulk mode (`setAutoSave(false)` + `flush()`), covered by TC-053; per-change saving remains the default for durability.

## Template for your own entries
`DBG-0N - title | Observed | Investigation | Root cause | Correction | Re-test (command and result)`
