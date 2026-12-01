# CÈDRE Companion Native Android

تطبيق Android أصلي مستقل عن مشروع Expo السابق. بُني باستخدام Kotlin وJetpack Compose، ويعمل بأسلوب Local-first.

## المزايا في Beta 0.1.0

- لوحة يومية وملخص الإنجاز.
- إدارة مهام مع المشروع والتصنيف والأولوية والمدة والحالة.
- نقل المهام غير المكتملة إلى الغد.
- بنك أفكار مستقل بتصنيف P0/P1/P2/Archive.
- نقاط توقف واستئناف تحفظ سياق المشروع.
- موعد إغلاق الدوام وتنبيهان محليان.
- بوابة GitHub قراءة آمنة للمستودعات العامة دون تخزين رموز سرية.
- تخزين محلي عبر SQLite دون خادم خارجي.

## البناء

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="/Users/hoggas/Library/Android/sdk"
export GRADLE_USER_HOME="/Volumes/HIKSEMI/Android/.gradle-native"
./gradlew :app:assembleDebug
```

حزمة التطبيق `com.cedre.companion.nativeapp` حتى يمكن تثبيتها بجانب النسخة السابقة دون تعارض.
