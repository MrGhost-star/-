# حالة المشروع | Project Status

## العربية
آخر تحديث: 27 ديسمبر 2026.

### الموجود
- تطبيق Android مبني بـ Kotlin وJetpack Compose بهوية RTL موحدة (أخضر غابي/عاجي). الرئيسية تعرض قراءة Libre 3 من مصدر الحساس فقط، وتبويبات الاستخدام اليومي الظاهرة هي الرئيسية والجلوكوز والجدول والتغذية والأدوية؛ بقية الخدمات تفتح من الرئيسية.
- سجلات للقراءات والوجبات والأدوية والنشاط والنوم والأعراض والتحاليل والمواعيد.
- شاشة الجلوكوز والجدول والتغذية أعيد ترتيبها حول Libre 3: تستخدم اختيار القراءات الموسومة SENSOR_DIRECT فقط للبطاقة والمنحنى ومقارنات الوجبات.
- الجدول يعرض سبع فترات يومية؛ غياب البيانات في فترة لا يعني أن المستخدم فوّت فحص وخز إصبع، والإدخالات اليدوية والمستوردة تبقى منفصلة.
- الارتباط الغذائي زمني فقط ولا يثبت السببية.
- جدول قياس يومي بقالب موحد من سبع خانات، ومتوسط يحسب تلقائيًا من الخانات المعبأة فقط، ورسوم بيانية. السجل محلي لكل تثبيت ولا تُضمّن بيانات المستخدم في المستودع العام.
- تنبيهات وتذكيرات محلية، وتقارير PDF/CSV ونسخ احتياطي مشفر.
- النسخ الاحتياطي يشمل جداول Room الثمانية عشر ومعرّفات السجلات ويُستعاد داخل معاملة واحدة.
- TIR زمني من القراءات الموسومة كمصدر حساس عبر جسر Juggluco الحالي، مع استبعاد الفجوات التي تزيد على 15 دقيقة؛ لا تدخل القراءات اليدوية أو CSV غير الموثق في TIR/GMI. هذا لا يعني وجود Bluetooth مستقل.
- استيراد CSV يحافظ على وقت القياس الأصلي ويرفض الصفوف بلا Epoch milliseconds صالح.

### غير المكتمل
- اتصال Libre 3 / Libre 3 Plus المباشر عبر Bluetooth: غير منفذ.
- جسر Juggluco: مسار اختياري يحتاج اختبارًا على حساس وهاتف حقيقيين.
- استمرار الحساس والتنبيهات على Infinix Smart 10: لم يثبت ميدانيًا.
- تشفير قاعدة Room نفسها: غير منفذ في النسخة الحالية.
- إعدادات DataStore وتفضيلات الواجهة لا تدخل في النسخة الاحتياطية حاليًا.
- المزامنة السحابية والمشاركة العائلية الآلية: غير منفذة.
- نسخة iOS: غير موجودة؛ الكود الحالي Android/Kotlin.
- المساعد: قواعد محلية ومحتوى مُعدّ مسبقًا، وليس نموذجًا لغويًا محليًا.

لا تستخدم التطبيق بديلًا عن تطبيق Abbott أو جهاز مراقبة معتمد. لا تعتمد على قراءة أو تنبيه قبل التحقق من المصدر والحداثة والدقة.

## English
Last updated: 27 December 2026.

### Present
- Android application built with Kotlin and Jetpack Compose with a unified Arabic RTL identity (forest green/warm ivory). Home is Libre 3 sensor-first; the visible primary tabs are Home, Glucose, Schedule, Nutrition, and Medication. Less-used services open from Home.
- Local glucose, meal, medication, activity, sleep, symptom, lab, and appointment records.
- Glucose, schedule, and nutrition views are being aligned around Libre 3: the sensor card/chart and meal comparisons use SENSOR_DIRECT readings only.
- The schedule shows seven daily time windows; an empty window is missing sensor data, not a missed finger-stick. Manual/imported values remain separate.
- Meal-to-glucose association is temporal and does not prove causality.
- Shared seven-slot daily measurement template with a calculated average based only on populated slots; personal readings remain local to each app installation.
- Local alerts/reminders, PDF/CSV reports, and password-encrypted backups covering all 18 Room tables and record IDs.
- Time-weighted TIR uses sensor-source readings received through the current Juggluco bridge and excludes gaps over 15 minutes; manual and unverified CSV imports are excluded from TIR/GMI. This does not imply standalone Bluetooth support.
- CSV import preserves measurement timestamps and rejects rows without valid epoch milliseconds.

### Incomplete
- Direct Libre 3 / Libre 3 Plus Bluetooth connection: not implemented.
- Juggluco bridge: optional code path; real phone and sensor validation is required.
- Background sensor delivery and alerts on Infinix Smart 10: not field-verified.
- Room database encryption: not implemented.
- DataStore application preferences are not yet included in the backup.
- Cloud sync and automatic family sharing: not implemented.
- iOS app: not present; current codebase is Android/Kotlin.
- Assistant: local rules and curated content, not an on-device generative model.

Do not use this app as a replacement for Abbott or another approved glucose-monitoring method.


## Libre 3 direct engine integration — staged work

### العربية
- اعتماد GPL-3.0-or-later للمستودع وحفظ نص الترخيص وإشعار حقوق Juggluco.
- تثبيت مصدر المراجعة على Juggluco commit `81f59687334771a44a6e348994f95f0065a671b5` (12.0.4).
- المحرك لم يُنقل بعد إلى وحدة Sukkari؛ وحدة Juggluco الحالية تطبيق كامل وليست مكتبة جاهزة. يلزم فصل كود GATT وJNI والتشفير وإدارة حالة الحساس أولًا.
- لم تُضمّن مكتبات ثنائية مجهولة المصدر أو مفاتيح. لا تزال قراءات BLE المباشرة غير متاحة في هذا الإصدار.
- يستمر الجسر المحلي الاختياري ولا يُوقف اتصال Abbott تلقائيًا.
- التفاصيل والخطوات: `docs/LIBRE3_DIRECT_INTEGRATION.md`.

### English
- Adopted GPL-3.0-or-later for the repository and preserved the license and Juggluco attribution.
- Pinned the reviewed upstream source to Juggluco commit `81f59687334771a44a6e348994f95f0065a671b5` (12.0.4).
- The engine has not yet been ported into Sukkari; upstream's current Common module is a full Android app, not a drop-in library. GATT, JNI/crypto, and sensor lifecycle code must be isolated first.
- No unverified binary libraries or keys have been bundled. Direct BLE glucose readings are still unavailable in this build.
- The optional local bridge remains enabled as a fallback; Sukkari does not automatically take over or stop Abbott.
- See `docs/LIBRE3_DIRECT_INTEGRATION.md` for the extraction and test plan.
