# Sukkari | سُكّري

> تطبيق عربي لإدارة السكري وتسجيل الجلوكوز — Android أولًا.
> Arabic-first diabetes management and glucose logging app — Android first.

---

# العربية

## المشروع
**Sukkari (سُكّري)** تطبيق أندرويد لإدارة سجلات السكري محليًا: قراءات الجلوكوز والوجبات والأدوية والنشاط والأعراض والتحاليل والتنبيهات والتقارير. المشروع قيد التطوير والاختبار، ولا يعني وجود شاشة أن الميزة اجتازت التحقق الميداني أو السريري.

## الميزات الموجودة في قاعدة المشروع

- **الرئيسية:** لوحة Android مُعاد تصميمها تجمع بطاقة القراءة وحداثتها، التسجيل السريع والصوتي، منحنى الجلوكوز، ملخص آخر 24 ساعة، التنبيهات والمواعيد.
- **الجلوكوز والمراقبة:** سجل القراءات مع المصدر والوقت، رسوم بيانية، تاريخ القراءات، وحالة البيانات المتاحة.
- **جدول القياسات:** قالب يومي موحد بسبع خانات، ومتوسط يومي يُحسب تلقائيًا من الخانات المدخلة فقط، مع التقويم وحفظ السجلات محليًا. بيانات كل تثبيت تبقى على جهاز المستخدم ولا تُضمّن في الشفرة المصدرية.
- **التغذية:** تسجيل الوجبات والأطعمة السعودية، والكربوهيدرات والسعرات والعناصر الغذائية والملاحظات.
- **الأدوية:** ملف الدواء والجرعة الموصوفة التي يدخلها المستخدم، مواعيد التذكير، وسجلات TAKEN/MISSED ومتابعة المخزون.
- **النشاط والنوم والأعراض:** توثيق النشاط ومدته، النوم، الأعراض، وربط الأحداث زمنيًا بالسجلات.
- **التحاليل والمواعيد:** حفظ نتائج التحاليل الطبية ومواعيد المتابعة وملاحظات الطبيب.
- **السلامة والطوارئ:** ملف الطوارئ، جهات الاتصال، والخطة التي يدخلها المستخدم أو الطبيب، وسجل الحوادث.
- **التنبيهات والتذكيرات:** تنبيهات محلية وقنوات إشعار منفصلة وتذكيرات قابلة للجدولة.
- **المكتبة والمساعد:** محتوى صحي محلي ومساعد قائم على القواعد والمحتوى؛ ليس نموذجًا توليديًا محليًا ولا يشخّص أو يغيّر جرعات العلاج.
- **التحليلات:** المتوسط والتقلبات وبعض المؤشرات الإحصائية؛ TIR يُحسب زمنيًا من القراءات الموسومة كمصدر حساس عبر جسر Juggluco الحالي، مع استبعاد الفجوات التي تتجاوز 15 دقيقة. القراءات اليدوية وملفات CSV المستوردة غير الموثقة لا تُعامل كبيانات CGM، وهذا لا يعني وجود اتصال Bluetooth مستقل.
- **التقارير والنسخ الاحتياطي:** تصدير PDF وCSV، ونسخة احتياطية مشفرة بكلمة مرور تشمل جداول Room الثمانية عشر ومعرّفاتها وتُستعاد داخل معاملة واحدة.
- **الواجهة:** تصميم عربي RTL بخط IBM Plex Arabic، ألوان أخضر وعاجي، بطاقات واضحة، تنقل سفلي محسّن، ودعم المظهر الفاتح والداكن. إعادة التصميم الحالية بدأت بالرئيسية والتنقل، وبقية الشاشات تُحدّث على مراحل.

## حالة Libre 3 وLibre 3 Plus
- **الاتصال المباشر المستقل عبر Bluetooth غير منفذ.** فاحص BLE يبحث عن الأجهزة القريبة فقط ولا يقرأ بيانات المستشعر.
- يوجد مسار اختياري لاستيراد البيانات عبر جسر Juggluco المحلي (بث أو HTTP على loopback).
- جسر Juggluco يحتاج إعدادًا واختبارًا على هاتف ومستشعر فعليين.
- لا توقف تطبيق Abbott أو وسيلة المراقبة المعتمدة لديك اعتمادًا على هذا المشروع.

## الأمان والخصوصية
- لا توجد مزامنة سحابية أو مشاركة عائلية سحابية في النسخة الحالية.
- ملفات النسخ الاحتياطي V2 مشفرة بكلمة مرور، وتشمل جداول Room الثمانية عشر ومعرّفات السجلات، وتُستعاد داخل معاملة واحدة؛ إعدادات DataStore لا تدخل فيها بعد.
- رمز PIN الجديد يُخزّن كهاش PBKDF2 مع ملح عشوائي؛ لكنه ليس بديلًا عن تشفير قاعدة البيانات.
- البيانات محلية ضمن مساحة التطبيق الخاصة في Android. **تشفير قاعدة Room نفسها غير منفذ بعد**؛ لذلك لا تصف النسخة الحالية بأنها مشفرة بالكامل.
- لا تضع مفاتيح API أو كلمات مرور أو ملفات توقيع Android في Git، ولا ترفع تقارير طبية أو نسخًا احتياطية إلى مستودعات عامة.

## التنزيل
تُنشر ملفات APK والشفرة المصدرية المضغوطة بصيغتي ZIP وTAR.GZ في صفحة الإصدارات بعد نشر إصدار موسوم:
- [أحدث إصدار](https://github.com/MrGhost-star/-/releases/latest)
- [APK للاختبار](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-debug.apk)
- [الشفرة المصدرية ZIP](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.zip)
- [الشفرة المصدرية TAR.GZ](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.tar.gz)

قد لا تتوفر الملفات حتى ينجح أول إصدار آلي. APK الاختبار موقّع بمفتاح Debug وليس نسخة إنتاج للمتاجر. إصدار الإنتاج يحتاج مفتاح توقيع خاصًا خارج GitHub.

أرشيف المصدر للفرع الجاري (لا يحتاج إلى إصدار منشور):
- [تنزيل المصدر الحالي ZIP](https://github.com/MrGhost-star/-/archive/refs/heads/stabilize-and-restructure-sukkari.zip)
- [تنزيل المصدر الحالي TAR.GZ](https://github.com/MrGhost-star/-/archive/refs/heads/stabilize-and-restructure-sukkari.tar.gz)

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
راجع [دليل المساهمة](CONTRIBUTING.md) و[سجل التغييرات](CHANGELOG.md). كل تغيير وظيفي يحدّث هذا README بالعربية أولًا ثم الإنجليزية، مع تحديث حالة المشروع؛ وتُحدّث وثيقة الأمان عند تغيّر البيانات أو الصلاحيات أو التشفير.

## الترخيص
لم يُحدَّد ترخيص مفتوح المصدر بعد. النشر العام لا يمنح تلقائيًا إذن إعادة الاستخدام أو إعادة التوزيع. أضف ملف LICENSE بعد اختيار الترخيص.

---

# English

## Project
**Sukkari** is an Arabic-first Android application for local diabetes records: glucose readings, meals, medication, activity, symptoms, laboratory results, alerts, and reports. It is under development; a screen or code module is not proof of real-device or clinical validation.

## Codebase features

- **Home:** refreshed native Android dashboard with reading freshness, quick manual and voice logging, glucose chart, 24-hour summary, alerts, and appointments.
- **Glucose monitoring:** timestamped readings with source labels, charts, history, and available data status.
- **Daily schedule:** a shared seven-slot template with a live daily average calculated only from populated slots, calendar navigation, and local history. User readings remain in the app's local device database and are never bundled into the public source.
- **Nutrition:** meal and Saudi-food logging, carbohydrates, calories, nutrients, and notes.
- **Medication:** user-entered prescribed medication details, reminders, TAKEN/MISSED logs, and stock tracking.
- **Activity, sleep, and symptoms:** duration-based activity records, sleep logs, symptom records, and timeline context.
- **Labs and appointments:** laboratory results, follow-up appointments, and clinician notes.
- **Safety and emergency:** emergency profile, contacts, user/clinician-entered plans, and incident history.
- **Alerts and reminders:** local alerts, separate notification channels, and scheduled reminders.
- **Health library and assistant:** local reference content and a rule/content-based assistant; it is not an on-device generative model, does not diagnose, and does not change medication doses.
- **Analytics:** averages, variability, and selected statistical indicators. TIR is time-weighted from sensor-source readings received through the current Juggluco bridge and excludes gaps longer than 15 minutes. Manual readings and unverified CSV imports are not treated as CGM data; this does not imply standalone Bluetooth connectivity.
- **Reports and backup:** PDF/CSV export and a password-encrypted backup covering all 18 Room tables and record IDs, restored in one database transaction.
- **Interface:** Arabic RTL, IBM Plex Arabic, forest-green and warm-ivory palette, clearer cards, refined bottom navigation, and light/dark modes. The current redesign starts with Home and navigation; remaining screens will be refreshed incrementally.

## Libre 3 / Libre 3 Plus status
- **Direct standalone Bluetooth sensor connectivity is not implemented.** BLE performs discovery only; it does not read sensor glucose data.
- An optional local Juggluco bridge imports readings through broadcasts or loopback HTTP.
- The Juggluco path requires configuration and real phone/sensor validation.
- Do not discontinue Abbott or another approved glucose-monitoring method based on this project.

## Security and privacy
- Cloud sync and cloud family sharing are not implemented.
- V2 backups are password-encrypted, include all 18 Room tables and record IDs, and restore atomically; DataStore preferences are not included yet.
- New PIN hashes use PBKDF2 with a random salt; a PIN is not a substitute for database encryption.
- Records are stored in Android private app storage. **Room database encryption is not implemented yet**; do not describe this build as fully encrypted at rest.
- Never commit API keys, passwords, signing keys, medical reports, or backup files.

## Downloads
APK builds and compressed source archives (ZIP and TAR.GZ) are published on GitHub Releases after a version tag is created:
- [Latest release](https://github.com/MrGhost-star/-/releases/latest)
- [Debug APK](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-debug.apk)
- [Source code ZIP](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.zip)
- [Source code TAR.GZ](https://github.com/MrGhost-star/-/releases/latest/download/Sukkari-source.tar.gz)

The files are unavailable until the first automated release succeeds. The debug APK is not a production store build. A production release requires a private signing key kept outside GitHub.

Current branch source archives (available without a tagged release):
- [Download current source ZIP](https://github.com/MrGhost-star/-/archive/refs/heads/stabilize-and-restructure-sukkari.zip)
- [Download current source TAR.GZ](https://github.com/MrGhost-star/-/archive/refs/heads/stabilize-and-restructure-sukkari.tar.gz)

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
See [CONTRIBUTING.md](CONTRIBUTING.md) and [CHANGELOG.md](CHANGELOG.md). Every user-visible feature or behavior change must update this README in Arabic first and then English, plus project status. Update the security guide whenever data handling, permissions, or encryption changes.

## License
No open-source license has been selected yet. Public visibility alone does not grant permission to reuse or redistribute the code. Add a LICENSE file after choosing the intended license.
