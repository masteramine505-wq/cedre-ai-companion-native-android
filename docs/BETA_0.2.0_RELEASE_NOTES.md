# CÈDRE Companion Native Android — Beta 0.2.0

## Reliability first

This beta strengthens the local-first foundation without introducing accounts, cloud sync, tracking, advertising, or AI services.

- Tasks and ideas can now be edited.
- Invalid task/idea/checkpoint values are rejected before local persistence.
- Database v1 upgrades safely to v2 and now protects the single-active-checkpoint rule.
- Carrying unfinished work forward skips completed tasks and is safe to repeat.
- Reminder configuration now distinguishes a saved schedule from notification permission. Duplicate local alarms are canceled before replacement and schedules are restored after reboot/time changes.
- Delete operations ask for confirmation.
- Automatic Android backup/device transfer is disabled for this beta to protect private work context until a reviewed export/restore feature exists.

## Requirements

- Android 8.0 / API 26 or newer.
- Notifications are optional; Android 13+ permission is requested only when the user enables them.
- Reminders are intentionally inexact and can be deferred by Android for battery management.

## Verification completed

- Clean debug build: passed.
- Unit tests: 7 passed, 0 failed.
- Instrumented SQLite migration test: 1 passed on a local Android API 37 emulator.
- Lint: configured locally and in GitHub Actions; the local lint run did not complete in the available environment and is therefore not claimed as passed.

## Still to validate manually

- Notification delivery, reboot/time-change restoration, and full UI interaction paths on a physical device.

## Not included

- Manual export/import or encrypted backup.
- Cloud synchronization, accounts, telemetry, or private GitHub access.
- A production signing key or public release publication.
