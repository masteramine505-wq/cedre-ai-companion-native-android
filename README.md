# CÈDRE Companion Native Android

**CÈDRE Companion** is a local-first Android companion for daily work: tasks, ideas, work checkpoints, and a deliberate end-of-day routine. It is a standalone Kotlin and Jetpack Compose application, independent from the earlier Expo experiment.

> Experimental software. Review the source and use it at your own discretion.

**العربية:** CÈDRE Companion هو رفيق عمل شخصي يعمل محليًا أولًا لتنظيم المهام والأفكار ونقاط التوقف ومراجعة نهاية الدوام، دون خادم خارجي للوظائف الأساسية.

- [التعريف العربي الكامل](DESCRIPTION_AR.md)
- [Full English description](DESCRIPTION_EN.md)

## Privacy

Your tasks, ideas, and checkpoints are stored locally on your device. This beta does not require an account, does not include a backend, and does not embed API keys. The optional public-GitHub view is read-only and does not store an access token.

## Beta 0.1.0 features

- Daily dashboard and completion summary.
- Tasks with project, category, priority, duration, and status.
- Carry unfinished tasks to tomorrow.
- Independent idea vault using P0/P1/P2/Archive.
- Work checkpoints that preserve project context for resumption.
- Configurable end-of-day time with local reminders.
- Read-only public-GitHub view without token storage.
- Local SQLite persistence without a backend.

## Downloading the beta APK

Use the APK attached to the GitHub Release matching the source version. The Beta 0.1.0 APK is **debug-signed for testing**, not a production-signed or Play Store build. Android may show an installation warning; install only from the official GitHub release page and verify the published SHA-256 checksum.

## Requirements

- Android 8.0 (API 26) or newer.
- No network connection is required for the core local-first features.

## Data and backup

Your tasks, ideas, checkpoints, and preferences stay in the app's private on-device storage. Automatic Android cloud backup and device-to-device transfer are disabled (`android:allowBackup="false"`), so private work data is never silently copied to a backup provider. No export or restore feature exists on this branch; the reviewed password-encrypted export is available on the Beta 0.2.0 hardening branch.

## License

Licensed under the [Apache License 2.0](LICENSE). This license does not grant permission to use CÈDRE AI names, logos, or other trademarks beyond normal attribution.

## Build from source

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="/Users/hoggas/Library/Android/sdk"
export GRADLE_USER_HOME="/Volumes/HIKSEMI/Android/.gradle-native"
./gradlew :app:assembleDebug
```

The application ID is `com.cedre.companion.nativeapp`, allowing it to be installed alongside the previous experiment without conflict.

## Contributing

Issues and pull requests are welcome. Please do not submit credentials, personal data, generated APKs, or Android signing files.
