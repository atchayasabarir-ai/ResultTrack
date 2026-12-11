# Security Hardening

Approach aligned with the NIST Secure Software Development Framework (SP 800-218 v1.1), whose practice groups are
Prepare the Organization, Protect the Software, Produce Well-Secured Software and Respond to Vulnerabilities.

| SSDF group | Control in this project | Where / evidence |
|------------|------------------------|------------------|
| Produce Well-Secured Software | Whitelist input validation (id, name, subject, marks range) | `Validator`; tests TC-001..021 |
| Produce Well-Secured Software | Storage-format injection prevented: `, ; :` cannot be stored | TC-010, 016, 017 |
| Produce Well-Secured Software | No command execution, reflection or hard-coded secrets in source | `ops/security-check.sh` (stage 1 of the pipeline) |
| Produce Well-Secured Software | Minimal attack surface: no third-party libraries, no network code | `docs/DEPENDENCIES.md` (generated) |
| Produce Well-Secured Software | Errors do not leak stack traces to the user; details go to the log | `Main.interactive`, `AppLogger` |
| Protect the Software | Release integrity: SHA-256 of the JAR recorded in staging and compared before production | `deploy/staging/.verified`, production script |
| Protect the Software | No secrets or backups in Git (`backups/`, `data/`, `deploy/` ignored; no `.env`/key files allowed) | `.gitignore`, security check |
| Protect the Software | Crash-safe data writes (temp file + atomic move) | TC-051 |
| Respond to Vulnerabilities | Backups, fast rollback, health checks, logs with WARN/ERROR levels | `ops/backup.sh`, `ops/release-rollback.sh`, `ops/monitor.sh` |

## What is NOT covered (be honest in the report)
- No authentication, authorisation or encryption of the data file; protection relies on operating-system file permissions.
- The security check is a static pattern scan, not a penetration test or dependency-vulnerability scanner.
- No concurrent-access protection (see ARCHITECTURE.md limitations).
