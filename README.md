# Sukkari | سُكّري

> تطبيق عربي لإدارة السكري وتسجيل الجلوكوز — Android أولًا.
> Arabic-first diabetes management and glucose logging app — Android first.

---

# العربية

## المشروع
**Sukkari (سُكّري)** تطبيق أندرويد لإدارة سجلات السكري محليًا: قراءات الجلوكوز والوجبات والأدوية والنشاط والأعراض والتحاليل والتنبيهات والتقارير. المشروع قيد التطوير والاختبار، ولا يعني وجود شاشة أن الميزة اجتازت التحقق الميداني أو السريري.

## الميزات الموجودة في قاعدة المشروع

- **الرئيسية:** لوحة Android تعتمد على قراءات Libre 3 المسجلة من مصدر الحساس فقط، وتعرض حالة مصدر البيانات وحداثة آخر قراءة، منحنى الحساس وملخص آخر 24 ساعة. الإدخال اليدوي خيار ثانوي ولا يستبدل قراءة الحساس.
- **الجلوكوز والمراقبة:** شاشة sensor-first تعرض قراءات Libre 3 فقط في البطاقة والمنحنى ومؤشرات CGM؛ القراءات اليدوية والمستوردة محفوظة كمصادر منفصلة ولا تتقدم على قراءة الحساس.
- **جدول Libre 3:** سبع فترات يومية لعرض قراءات الحساس ضمن أوقات اليوم، مع تقويم وملخص أسبوعي. الفترة الخالية تعرض «لا توجد بيانات حساس» ولا تُحسب كقياس فائت أو مطالبة بوخز الإصبع. الإدخالات اليدوية والمستوردة تظهر منفصلة ولا تدخل في مؤشرات الحساس.
- **التغذية:** تسجيل الوجبات والأطعمة السعودية والخليجية والكربوهيدرات والسعرات والعناصر الغذائية والصور والملاحظات. الارتباط الزمني حول الوجبة يعتمد على قراءات Libre 3 فقط، وهو لا يثبت أن الوجبة سببت تغير الجلوكوز.
- **الأدوية:** ملف الدواء والجرعة الموصوفة التي يدخلها المستخدم، مواعيد التذكير، وسجلات TAKEN/MISSED ومتابعة المخزون.
- **النشاط والنوم والأعراض:** توثيق النشاط ومدته، النوم، الأعراض، وربط الأحداث زمنيًا بالسجلات.
- **التحاليل والمواعيد:** حفظ نتائج التحاليل الطبية ومواعيد المتابعة وملاحظات الطبيب.
- **السلامة والطوارئ:** ملف الطوارئ، جهات الاتصال، والخطة التي يدخلها المستخدم أو الطبيب، وسجل الحوادث.
- **التنبيهات والتذكيرات:** تنبيهات محلية وقنوات إشعار منفصلة وتذكيرات قابلة للجدولة.
- **المكتبة والمساعد:** محتوى صحي محلي ومساعد قائم على القواعد والمحتوى؛ ليس نموذجًا توليديًا محليًا ولا يشخّص أو يغيّر جرعات العلاج.
- **التحليلات:** المتوسط والتقلبات وبعض المؤشرات الإحصائية؛ TIR يُحسب زمنيًا من القراءات الموسومة كمصدر حساس عبر جسر Juggluco الحالي، مع استبعاد الفجوات التي تتجاوز 15 دقيقة. القراءات اليدوية وملفات CSV المستوردة غير الموثقة لا تُعامل كبيانات CGM، وهذا لا يعني وجود اتصال Bluetooth مستقل.
- **التقارير والنسخ الاحتياطي:** تصدير PDF وCSV، ونسخة احتياطية مشفرة بكلمة مرور تشمل جداول Room الثمانية عشر ومعرّفاتها وتُستعاد داخل معاملة واحدة.
- **الواجهة والتنقل:** هوية موحدة RTL بخط IBM Plex Arabic وأخضر غابي وعاجي ولمسات نعناع ومشمشي. التبويبات الأساسية الظاهرة: الرئيسية، الجلوكوز، الجدول، التغذية، الأدوية. «بقية الخدمات» متاحة من أعلى الرئيسية، وليست تبويبًا سفليًا يزاحم الاستخدام اليومي.

## حالة Libre 3 وLibre 3 Plus
- **الاتصال المباشر المستقل عبر Bluetooth ما زال غير منفذ.** فاحص BLE الحالي يكتشف الأجهزة القريبة فقط ولا يقرأ بيانات المستشعر.
- تم اختيار محرك Android مفتوح المصدر من Juggluco لدمجه بعد عزله عن تطبيقه الأصلي؛ مصدر المراجعة مثبت في [إشعار Juggluco](third_party/Juggluco/README.md).
- تفاصيل الترخيص والتبعيات وخطوات الدمج والاختبار في [خطة دمج Libre 3 المباشر](docs/LIBRE3_DIRECT_INTEGRATION.md).
- الجسر المحلي الحالي عبر Juggluco ما زال اختياريًا ويحتاج إعدادًا واختبارًا على هاتف ومستشعر فعليين.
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
المشروع مرخص وفق GNU GPL-3.0-or-later؛ راجع ملف [LICENSE](LICENSE). يَظهر إشعار مصدر Juggluco ونسخته المثبتة في `third_party/Juggluco/README.md`. لا يعني وجود ملفات الترخيص وإشعار المصدر أن محرك Libre 3 قد نُقل أو أصبح قابلًا للتشغيل بعد.

---

# English

## Project
**Sukkari** is an Arabic-first Android application for local diabetes records: glucose readings, meals, medication, activity, symptoms, laboratory results, alerts, and reports. It is under development; a screen or code module is not proof of real-device or clinical validation.

## Codebase features

- **Home:** refreshed sensor-first dashboard that displays only saved Libre 3 sensor readings, bridge/data freshness, sensor glucose chart and 24-hour summary. Manual entry remains secondary.
- **Glucose monitoring:** sensor-first card, charts, and CGM indicators use only Libre 3 sensor-source readings. Manual and imported records remain separate and cannot overwrite the sensor's latest value.
- **Libre 3 schedule:** seven daily time windows with calendar and weekly summaries. Empty windows show missing sensor data, not a missed finger-stick; manual and imported readings are displayed separately and excluded from CGM indicators.
- **Nutrition:** Saudi/Gulf meal catalog, carbohydrates, calories, nutrients, photos, and notes. Meal timing comparisons use Libre 3 sensor readings only and explicitly do not establish causality.
- **Medication:** user-entered prescribed medication details, reminders, TAKEN/MISSED logs, and stock tracking.
- **Activity, sleep, and symptoms:** duration-based activity records, sleep logs, symptom records, and timeline context.
- **Labs and appointments:** laboratory results, follow-up appointments, and clinician notes.
- **Safety and emergency:** emergency profile, contacts, user/clinician-entered plans, and incident history.
- **Alerts and reminders:** local alerts, separate notification channels, and scheduled reminders.
- **Health library and assistant:** local reference content and a rule/content-based assistant; it is not an on-device generative model, does not diagnose, and does not change medication doses.
- **Analytics:** averages, variability, and selected statistical indicators. TIR is time-weighted from sensor-source readings received through the current Juggluco bridge and excludes gaps longer than 15 minutes. Manual readings and unverified CSV imports are not treated as CGM data; this does not imply standalone Bluetooth connectivity.
- **Reports and backup:** PDF/CSV export and a password-encrypted backup covering all 18 Room tables and record IDs, restored in one database transaction.
- **Interface and navigation:** unified Arabic RTL identity with IBM Plex Arabic, forest green, warm ivory, mint and apricot accents. Five primary tabs stay visible: Home, Glucose, Schedule, Nutrition, and Medication. Less-used tools are opened from Home, not a bottom-bar More tab.

## Libre 3 / Libre 3 Plus status
- **Standalone direct Bluetooth connectivity is still not implemented.** The current BLE scanner discovers nearby devices only; it does not read sensor glucose data.
- An Android open-source Juggluco engine has been selected for extraction from its original app; the reviewed source revision is pinned in the [upstream notice](third_party/Juggluco/README.md).
- Licensing, dependencies, extraction boundaries, and validation gates are documented in [the direct integration plan](docs/LIBRE3_DIRECT_INTEGRATION.md).
- The existing local Juggluco bridge remains optional and requires real phone/sensor validation.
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
The project is licensed under GNU GPL-3.0-or-later; see [LICENSE](LICENSE). Juggluco attribution and the reviewed source revision are recorded in `third_party/Juggluco/README.md`. The license and attribution files do not mean the Libre 3 engine has been ported or is runnable yet.
