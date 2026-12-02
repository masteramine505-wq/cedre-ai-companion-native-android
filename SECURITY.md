# Security Policy

## Scope and data model

CÈDRE Companion Beta 0.2.0 is local-first. It has no account system, cloud backend, analytics SDK, advertising SDK, or AI integration. Tasks, ideas, checkpoints, and reminder preferences are stored in the Android app-private SQLite database.

Automatic Android cloud backup and device-transfer backup are disabled for this beta because the application stores private work context. Instead, it uses an explicit, user-controlled encrypted export/restore flow. The app does not provide automatic cloud synchronization.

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

## Encrypted backup format

Version 1 uses AES-256-GCM with a fresh random 96-bit nonce and 128-bit salt, PBKDF2-HMAC-SHA-256 (600,000 iterations), authenticated header and a bounded 8 MiB payload. The password is not saved. Restore validates schema and record values before a single transaction and refuses nonempty workspaces. Backup covers only tasks, ideas and checkpoints. The user chooses a document provider, which may independently sync encrypted bytes. The database itself remains app-private and unencrypted.
