# Security Policy

## Scope and data model

CÈDRE Companion Beta 0.2.0 is local-first. It has no account system, cloud backend, analytics SDK, advertising SDK, or AI integration. Tasks, ideas, checkpoints, and reminder preferences are stored in the Android app-private SQLite database.

Automatic Android cloud backup and device-transfer backup are disabled for this beta because the application stores private work context and does not yet provide a reviewed, user-controlled export/restore flow.

## Supported version

Only the latest source on the default branch and the latest published beta are supported for security reports.

## Reporting a vulnerability

Do not publish credentials, personal notes, database copies, or proof-of-concept attacks in a public issue. Use GitHub's private security-advisory/reporting facility if enabled for the repository, or contact the CÈDRE AI project owner privately through the repository profile.

Include: affected version, Android version/device, reproducible steps using synthetic data, impact, and any mitigation. Do not attempt to access other users' data or services.

## Current security posture

- No network access is required for core functionality.
- The optional GitHub browser link accepts only a validated username and opens public pages.
- Notification receivers are non-exported and PendingIntents are immutable.
- No exact-alarm permission is requested.
- Database encryption is not implemented. Android's app sandbox is the current protection boundary; full device compromise is outside this beta's protection model.
