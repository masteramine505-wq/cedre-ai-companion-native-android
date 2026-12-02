# Changelog

All notable changes are documented here.

## 0.2.0-beta — 2026-12-02

### Added

- Versioned SQLite schema migration from version 1 to version 2.
- Central validation for tasks, ideas, checkpoints, schedules, and GitHub usernames.
- Task and idea editing, destructive-action confirmation, and user-facing local-save feedback.
- ViewModel-owned application state and background local database work.
- Notification rescheduling after reboot, app upgrade, time changes, and timezone changes.
- Unit tests for validation and schedule contracts.
- CI workflow for build, unit tests, lint, and report artifacts.

### Changed

- Rollover only moves pending/in-progress tasks; completed tasks remain on their original day.
- Reminder scheduling cancels previous local alarms before replacing them and intentionally avoids exact-alarm permission.
- Automatic Android backup/device transfer is disabled for private work data pending a reviewed user-controlled export/restore feature.

### Known limitations

- Android may delay inexact alarms.
- No manual encrypted export/restore yet.
- No instrumented-device database migration test has been run in this environment.
