# Beta 0.2.0 Security Review

Date: 2026-12-02
Scope: local source, manifest, Gradle configuration, local persistence, and notification flow. No production services or user data were accessed.

## Resolved findings

| ID | Severity | Evidence | Remediation | Verification |
| --- | --- | --- | --- | --- |
| SEC-01 | Medium | `Data.kt` version 1 had an empty `onUpgrade`; future updates could silently skip schema work. | Versioned migration to database v2, indexes, and a unique partial index enforcing one active checkpoint. The migration preserves v1 tables and records. | Clean debug build and a passing v1→v2 Android-emulator migration test. |
| SEC-02 | Medium | Task status, priority, tier, duration, and GitHub username were accepted without central validation. | Central typed validation rejects unsupported values, unreasonable durations, and unsafe profile URL input. | 7 local unit tests pass. |
| SEC-03 | Medium | Old local alarms were not canceled; permission denial was not distinguished from scheduling. | Idempotent cancel-and-replace scheduling, immutable PendingIntents, permission-aware UI feedback, and boot/time/timezone restoration. | Clean debug build and unit schedule parsing tests; real-device delivery remains unverified. |
| SEC-04 | Medium | `allowBackup=true` could transfer private work data through system backup without a reviewed restore model. | Automatic backup/device transfer disabled; defensive XML rules added and privacy behavior documented. | Manifest compiles in debug build. |
| SEC-05 | Low | Hard-coded SSD build directory prevented portable CI and could conceal non-portable build behavior. | Build output is portable by default; `CEDRE_BUILD_DIR` is an explicit optional local override. | Clean build succeeded without the override. |

## Accepted / deferred risks

| ID | Severity | Risk | Rationale and next step |
| --- | --- | --- | --- |
| SEC-06 | Medium | SQLite is not encrypted. | The current beta relies on Android's app sandbox and device lock. Adding database encryption would add compatibility and key-management complexity. Reassess before storing highly sensitive data or implementing export. |
| SEC-07 | Low | No user-controlled encrypted export/restore. | Automatic backup is disabled rather than risking silent transfer. Design and test an explicit export/import format before enabling backup. |
| SEC-08 | Low | Dependencies were reviewed from manifests only; no online vulnerability database scan was run. | No dedicated local scanner was available and no dependency upgrade was performed blindly. Run Dependabot/OSV or a vetted scanner in CI before a wider release. |

## Controls confirmed by source inspection

- Core workflow has no network requirement, account, analytics, advertising, API key, or cloud backend.
- The only exported component is the launcher activity. Reminder receivers are non-exported.
- Reminder and opening PendingIntents are immutable.
- Exact alarm permission is absent.
- GitHub navigation validates the username and constructs a fixed `https://github.com/<username>` URI.
- `.gitignore` excludes local properties, signing material, APKs, build directories, and logs.

## Not evidence of production security

### Lint security follow-up

The previous Lint report recorded 0 errors and 22 warnings. The notification permission race, the API 33 permission request guard, and protected broadcast action validation have been addressed in source. Both notification receivers now reject unexpected actions; the alarm receiver additionally requires a matching known reminder code. Neither receiver has been exported, and no permissions were added.

Fresh Lint verification is pending: the Gradle 8.11.1 cache on the SSD failed to create a temporary Kotlin DSL class directory even with Java 21. The alternative internal cache lacked the required distribution and its download timed out. The old report is not evidence that the new changes compile or that the warnings have disappeared. Dependency update notices are not confirmed vulnerability findings; an advisory-based dependency review remains outstanding.

This review is source-level and local-build evidence only. It does not replace a device test, accessibility review, dependency vulnerability scan, or an independent security review before a production distribution.
