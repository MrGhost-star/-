# سجل التغييرات | Changelog

## 0.1.1 — 27 ديسمبر 2026 | إعادة تصميم Android على مراحل

### العربية
- توحيد التبويبات الأساسية: الرئيسية، الجلوكوز، الجدول، التغذية، الأدوية؛ ووضع بقية الخدمات داخل مدخل واضح من الرئيسية.
- جعل الرئيسية sensor-first: القراءة والرسوم وملخص 24 ساعة تعتمد على قراءات Libre 3 الموسومة كمصدر حساس فقط. الإدخال اليدوي خيار ثانوي.
- تحديث شاشة الجلوكوز لعرض حالة مصدر البيانات وحداثة القراءة، وفصل القراءات اليدوية والمستوردة.
- تحويل جدول القياسات إلى سبع فترات زمنية لقراءات Libre 3؛ غياب البيانات لا يُسمى «قياسًا فائتًا»، ولا يُطلب من المستخدم وخز الإصبع.
- إعادة تصميم شاشة التغذية وإضافة ملخص يومي، مع قصر مقارنة الوجبات على قراءات Libre 3 وتوضيح أن التزامن لا يثبت السببية.
- إضافة اختبارات لاختيار قراءات الحساس واستبعاد اليدوي والمستورَد والمحذوف، والتنقل والبحث في الأطعمة.

### English
- Unified the primary tabs: Home, Glucose, Schedule, Nutrition, and Medication. Less-used services are available from a clear Home entry.
- Made Home sensor-first: the latest reading, chart, and 24-hour metrics use only Libre 3 sensor-source readings. Manual entry is secondary.
- Updated glucose monitoring to surface data-source/freshness context and keep manual/imported values separate.
- Reframed the daily schedule as seven Libre 3 time windows; missing sensor data is not called a missed finger-stick.
- Redesigned Nutrition with a daily summary; meal comparisons use Libre 3 readings only and state that timing does not prove causality.
- Added tests for sensor-source selection, manual/imported/deleted exclusion, primary navigation, and food search.

> ملاحظة / Note: This is an incremental UI redesign, not clinical or real-device validation. Direct Abbott Libre 3 Bluetooth remains unimplemented; the optional Jugglco bridge requires device testing. Room database encryption remains incomplete.


## 0.1.0 — 27 ديسمبر 2026

### العربية
- إعادة تنظيم مشروع Android إلى وحدة Gradle قياسية داخل `app/`.
- توثيق عربي أولًا ثم إنجليزي للميزات والحالة والقيود الأمنية.
- منع حذف قاعدة البيانات تلقائيًا عند غياب ترحيل.
- استيراد CSV يحافظ على وقت القياس الحقيقي ويرفض الطوابع الزمنية غير الصالحة.
- حساب TIR زمنيًا من قراءات الحساس المباشرة فقط واستبعاد الفجوات الطويلة.
- تقوية تجزئة PIN باستخدام PBKDF2 وملح عشوائي.
- تقييد مستقبل البث للتحقق من هوية المرسل على Android 14+.
- ترقية النسخ الاحتياطية إلى V2 لتغطية جداول Room كافة واستعادة ذرية.
- إضافة CI ينتج APK تجريبيًا وملفات مصدر ZIP وTAR.GZ.
- فصل تنبيه انخفاض مخزون الدواء عن تنبيهات انتهاء الحساس.

### English
- Restructured the Android project into a standard Gradle `app/` module.
- Added Arabic-first and English project, feature, status, and security documentation.
- Removed automatic destructive Room migration fallback.
- CSV import preserves measurement timestamps and rejects invalid timestamps.
- TIR is time-weighted, uses direct sensor data only, and excludes long gaps.
- PIN hashing now uses PBKDF2 with a random per-PIN salt.
- Hardened exported broadcast sender validation on Android 14+.
- Upgraded encrypted backups to V2 with every Room table and atomic restore.
- Added CI for a debug APK and ZIP/TAR.GZ source archives.
- Added a dedicated low-medication-stock alert type instead of misusing the sensor-expiry type.

## قيد التطوير — إعادة تصميم تجربة Android

### العربية
- إضافة لوحة رئيسية عربية RTL جديدة بترتيب أوضح للقراءة، التسجيل السريع، الاختصارات، الملخصات، الرسم البياني، التنبيهات والمواعيد.
- إبقاء التسجيل الصوتي مع تأكيد المستخدم قبل حفظ القراءة أو الوجبة أو إرسال السؤال.
- تحسين مظهر عناصر التنقل السفلي مع الحفاظ على التبويبات الحالية.
- إعادة استخدام مكوّنات القراءة والتحليلات والبيانات الحالية بدل إنشاء بيانات تجريبية أو تغيير قاعدة البيانات.

### English
- Added a refreshed Arabic RTL Android home dashboard with clearer reading, quick actions, shortcuts, summaries, chart, alerts, and appointments.
- Preserved voice entry with explicit confirmation before saving a reading or meal or submitting a question.
- Refined bottom navigation while retaining the existing tabs.
- Reused the current glucose, analytics, and data components instead of adding demo readings or changing the database.

> ملاحظة / Note: اتصال Libre 3 المباشر غير منفذ بعد، وقاعدة Room غير مشفرة في هذه الدفعة. لا تستخدم APK الاختبار بدل جهاز أو تطبيق مراقبة معتمد.


## قيد التنفيذ — تهيئة دمج محرك Libre 3 المباشر

### العربية
- اختيار مشروع Juggluco كمصدر لمحرك Android BLE، وتثبيت نسخة المراجعة على `81f59687334771a44a6e348994f95f0065a671b5`.
- اعتماد GPL-3.0-or-later وحفظ ملف الترخيص وإشعار النسبة للمصدر.
- إضافة وثيقة تفصل تبعيات المحرك وخطة فصله واختباره.
- **لم يتم بعد دمج المحرك داخل تطبيق سُكّري؛ لا يوجد اتصال Libre 3 مباشر في APK الحالي.** يبقى الجسر المحلي اختياريًا.

### English
- Selected Juggluco as the Android BLE engine source and pinned the reviewed revision to `81f59687334771a44a6e348994f95f0065a671b5`.
- Adopted GPL-3.0-or-later and added the license and upstream attribution notice.
- Documented engine dependencies, extraction boundaries, and validation gates.
- **The engine is not yet integrated into the Sukkari app; the current APK has no direct Libre 3 connection.** The optional local bridge remains available.
