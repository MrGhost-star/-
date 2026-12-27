# سجل التغييرات | Changelog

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
