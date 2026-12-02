# CÈDRE Companion Native Android

**CÈDRE Companion** is a local-first Android companion for daily work: tasks, ideas, work checkpoints, and a deliberate end-of-day routine. It is a standalone Kotlin and Jetpack Compose application, independent from the earlier Expo experiment.

> Experimental software. Review the source and use it at your own discretion.

**العربية:** CÈDRE Companion هو رفيق عمل شخصي يعمل محليًا أولًا لتنظيم المهام والأفكار ونقاط التوقف ومراجعة نهاية الدوام، دون خادم خارجي للوظائف الأساسية.

- [التعريف العربي الكامل](DESCRIPTION_AR.md)
- [Full English description](DESCRIPTION_EN.md)

## Privacy

Your tasks, ideas, and checkpoints are stored locally on your device. This beta does not require an account, does not include a backend, and does not embed API keys. The optional public-GitHub view is read-only and does not store an access token.

## Beta 0.2.0 features

- Daily dashboard and completion summary.
- Tasks with project, category, priority, duration, and status.
- Carry unfinished tasks to tomorrow.
- Independent idea vault using P0/P1/P2/Archive.
- Work checkpoints that preserve project context for resumption.
- Configurable end-of-day time with local reminders.
- Read-only public-GitHub view without token storage.
- Local SQLite persistence without a backend.
- Validated local data, safe schema migration from Beta 0.1.0, and editable tasks and ideas.
- Permission-aware, inexact work-end reminders that are restored after device restart and time-zone changes.

## Downloading the beta APK

Use the APK attached to the GitHub Release matching the source version. The Beta APK is **debug-signed for testing**, not a production-signed or Play Store build. Android may show an installation warning; install only from the official GitHub release page and verify the published SHA-256 checksum.

## Requirements

- Android 8.0 (API 26) or newer.
- No network connection is required for the core local-first features.

## Data, backup, and notifications

- Core tasks, ideas, and checkpoints stay in the app's private on-device SQLite database. The beta has no account, analytics, cloud backend, or embedded API key.
- Automatic Android cloud backup and device-transfer backup are **disabled** in Beta 0.2.0. This avoids silently moving private work notes through a backup provider before a reviewed export/restore design exists. Manual export/import uses password-encrypted `.cedrebackup` files selected with the Android document picker. Restore only into an empty workspace. The file contains tasks, ideas and checkpoints, including dates and IDs, but not notification settings. Keep the passphrase safe; it cannot be recovered. A cancelled or failed export may leave an empty or incomplete document.
- Notifications are optional. Android 13+ asks for the notification permission only after you choose to enable reminders. The app does not request exact-alarm permission; Android may defer a reminder to protect battery life.
- The GitHub screen only opens a validated public profile URL. It stores no token and cannot access private repositories.

## License

Licensed under the [Apache License 2.0](LICENSE). This license does not grant permission to use CÈDRE AI names, logos, or other trademarks beyond normal attribution.

## Build from source

```bash
export JAVA_HOME="/path/to/JDK-17"
export ANDROID_HOME="/Users/hoggas/Library/Android/sdk"
export GRADLE_USER_HOME="/Volumes/HIKSEMI/Android/.gradle-native"
export CEDRE_BUILD_DIR="/private/tmp/cedre-companion-native-build/app" # only when building from HIKSEMI
./gradlew :app:assembleDebug
```

The application ID is `com.cedre.companion.nativeapp`, allowing it to be installed alongside the previous experiment without conflict.

## Verification

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Use JDK 17 for the current Gradle/Kotlin toolchain. See [SECURITY.md](SECURITY.md) for responsible disclosure and the current security posture.

## Contributing

Issues and pull requests are welcome. Please do not submit credentials, personal data, generated APKs, or Android signing files.
