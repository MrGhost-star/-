# Sukkari | سُكّري

> تطبيق عربي لإدارة السكري وتسجيل الجلوكوز — Android أولًا.
> Arabic-first diabetes management and glucose logging app — Android first.

---

# العربية

## المشروع
**Sukkari (سُكّري)** تطبيق أندرويد لإدارة سجلات السكري محليًا: قراءات الجلوكوز والوجبات والأدوية والنشاط والأعراض والتحاليل والتنبيهات والتقارير. المشروع قيد التطوير والاختبار، ولا يعني وجود شاشة أن الميزة اجتازت التحقق الميداني أو السريري.

## الميزات الموجودة في قاعدة المشروع
- لوحة رئيسية وسجل قراءات يدوية مع وقت ومصدر القراءة.
- مراقبة ورسوم بيانية وجدول يومي بسبع خانات وتقويم وسجلات تاريخية.
- التغذية والوجبات والأطعمة السعودية، والأدوية والالتزام والتذكيرات.
- النشاط والنوم والأعراض والتحاليل والمواعيد.
- قواعد تنبيه محلية وملف طوارئ ومكتبة صحية ومساعد محلي قائم على قواعد ومحتوى.
- تحليلات TIR زمنية من بيانات الحساس المباشرة فقط؛ لا تُحتسب القراءات اليدوية أو ملفات CSV المستوردة غير الموثقة كقراءات CGM.
- تقارير PDF وCSV ونسخ احتياطي مشفر بكلمة مرور يشمل جداول Room ومعرّفات السجلات.
- واجهة عربية RTL ووضع فاتح وداكن.

## حالة Libre 3 وLibre 3 Plus
- **الاتصال المباشر المستقل عبر Bluetooth غير منفذ.** فاحص BLE يبحث عن الأجهزة القريبة فقط ولا يقرأ بيانات المستشعر.
- يوجد مسار اختياري لاستيراد البيانات عبر جسر Juggluco المحلي (بث أو HTTP على loopback).
- جسر Juggluco يحتاج إعدادًا واختبارًا على هاتف ومستشعر فعليين.
- لا توقف تطبيق Abbott أو وسيلة المراقبة المعتمدة لديك اعتمادًا على هذا المشروع.

## الأمان والخصوصية
- لا توجد مزامنة سحابية أو مشاركة عائلية سحابية في النسخة الحالية.
- ملفات النسخ الاحتياطي V2 مشفرة بكلمة مرور، وتشمل جداول Room الثمانية عشر ومعرّفات السجلات، وتُستعاد داخل معاملة واحدة؛ إعدادات DataStore لا تدخل فيها بعد.
- رمز PIN الجديد يُخزّن كهاش PBKDF2 مع ملح عشوائي؛ لكنه ليس بديلًا عن تشفير قاعدة البيانات.
- البيانات محلية ضمن مساحة التطبيق الخاصة في Android. **تشفير قاعدة Room نفسها قيد الاستكمال والتحقق**؛ لا تصف النسخة الحالية بأنها مشفرة بالكامل.
- لا تضع مفاتيح API أو كلمات مرور أو ملفات توقيع Android في Git، ولا ترفع تقارير طبية أو نسخًا احتياطية إلى مستودعات عامة.

## التنزيل
تُنشر ملفات APK والشفرة المصدرية المضغوطة بصيغتي ZIP وTAR.GZ في صفحة الإصدارات بعد نشر إصدار موسوم:
- [أحدث إصدار](https://github.com/MrGhost-star/-/releases/latest)
- [APK للاختبار](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-debug.apk)
- [الشفرة المصدرية ZIP](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.zip)
- [الشفرة المصدرية TAR.GZ](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.tar.gz)

قد لا تتوفر الملفات حتى ينجح أول إصدار آلي. APK الاختبار موقّع بمفتاح Debug وليس نسخة إنتاج للمتاجر. إصدار الإنتاج يحتاج مفتاح توقيع خاصًا خارج GitHub.

## البناء محليًا
المتطلبات: Android Studio حديث، وJDK 21، وAndroid SDK Platform 37.

Windows PowerShell:
    .\gradlew.bat :app:testDebugUnitTest
    .\gradlew.bat :app:assembleDebug

macOS / Linux:
    chmod +x ./gradlew
    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

مسار APK:
    app/build/outputs/apk/debug/app-debug.apk

## بنية المشروع
    gradle/                 Gradle wrapper وversion catalog
    app/src/main/java/     شيفرة Kotlin
    app/src/main/res/      موارد Android والخطوط
    app/src/main/assets/   الأصول والمواد المرجعية
    app/src/test/          اختبارات JVM وRobolectric
    app/src/androidTest/   اختبارات Android على الجهاز
    docs/                   حالة المشروع والمتطلبات والأمان
    .github/workflows/      البناء والاختبار والنشر

## الاختبارات وحدود التحقق
اختبارات الوحدة وRobolectric لا تثبت اتصال حساس Libre 3 الحقيقي أو استمرار العمل بالخلفية على كل هاتف. يلزم اختبار الربط والتنبيهات وقفل الشاشة وإعادة التشغيل واستهلاك البطارية على جهاز فعلي. راجع docs/PROJECT_STATUS.md وdocs/SECURITY.md.

## المساهمة وتحديث التوثيق
راجع [دليل المساهمة](CONTRIBUTING.md). كل تغيير وظيفي يجب أن يحدّث هذا الملف بالعربية أولًا ثم الإنجليزية، مع تحديث سجل التغييرات وحالة المشروع؛ وتُحدّث وثيقة الأمان عند تغيير البيانات أو الصلاحيات أو التشفير.

## الترخيص
لم يُحدَّد ترخيص مفتوح المصدر بعد. النشر العام لا يمنح تلقائيًا إذن إعادة الاستخدام أو إعادة التوزيع. أضف ملف LICENSE بعد اختيار الترخيص.

---

# English

## Project
**Sukkari** is an Arabic-first Android application for local diabetes records: glucose readings, meals, medication, activity, symptoms, laboratory results, alerts, and reports. It is under development; a screen or code module is not proof of real-device or clinical validation.

## Codebase features
- Home dashboard and manual glucose logging with timestamps and source labels.
- Monitoring charts and a seven-slot schedule with calendar and historical records.
- Meal and Saudi-food logging, medication adherence, and reminders.
- Activity, sleep, symptom, lab, and appointment records.
- Local alert rules, emergency profile, health library, and a local rule/content-based assistant.
- Time-weighted TIR from direct sensor data only; manual readings and unverified CSV imports are not treated as CGM.
- PDF/CSV export and password-encrypted backup covering Room tables and record IDs.
- Arabic RTL interface with light and dark themes.

## Libre 3 / Libre 3 Plus status
- **Direct standalone Bluetooth sensor connectivity is not implemented.** BLE performs discovery only; it does not read sensor glucose data.
- An optional local Juggluco bridge imports readings through broadcasts or loopback HTTP.
- The Juggluco path requires configuration and real phone/sensor validation.
- Do not discontinue Abbott or another approved glucose-monitoring method based on this project.

## Security and privacy
- Cloud sync and cloud family sharing are not implemented.
- V2 backups are password-encrypted, include all 18 Room tables and record IDs, and restore atomically; DataStore preferences are not included yet.
- New PIN hashes use PBKDF2 with a random salt; a PIN is not a substitute for database encryption.
- Records are stored in Android private app storage. **Room database encryption is still pending**; do not describe this build as fully encrypted at rest.
- Never commit API keys, passwords, signing keys, medical reports, or backup files.

## Downloads
APK builds and compressed source archives (ZIP and TAR.GZ) are published on GitHub Releases after a version tag is created:
- [Latest release](https://github.com/MrGhost-star/-/releases/latest)
- [Debug APK](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-debug.apk)
- [Source code ZIP](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.zip)
- [Source code TAR.GZ](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.tar.gz)

The files are unavailable until the first automated release succeeds. The debug APK is not a production store build. A production release requires a private signing key kept outside GitHub.

## Build locally
Requirements: recent Android Studio, JDK 21, and Android SDK Platform 37.

Windows PowerShell:
    .\gradlew.bat :app:testDebugUnitTest
    .\gradlew.bat :app:assembleDebug

macOS / Linux:
    chmod +x ./gradlew
    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

Debug APK output:
    app/build/outputs/apk/debug/app-debug.apk

## Project structure
Source and resources live under app/src/main; JVM tests are in app/src/test and instrumented tests are in app/src/androidTest. Kotlin packages remain under the existing com.example namespace to avoid changing the installed app identity during restructuring.

## Testing limitations
Unit and Robolectric tests do not prove real Libre 3 connectivity, background delivery on every device, or clinical reliability. Real-device validation is required for sensor integration, alerts, screen-off operation, reboot recovery, and battery use. See docs/PROJECT_STATUS.md and docs/SECURITY.md.

## Contributing and documentation updates
See [CONTRIBUTING.md](CONTRIBUTING.md). Every user-visible feature or behavior change must update this README in Arabic first and then English, plus the changelog and project status. Update the security guide whenever data handling, permissions, or encryption changes.

## License
No open-source license has been selected yet. Public visibility alone does not grant permission to reuse or redistribute the code. Add a LICENSE file after choosing the intended license.
