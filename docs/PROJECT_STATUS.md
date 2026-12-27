# حالة المشروع | Project Status

## العربية
آخر تحديث: 27 ديسمبر 2026.

### الموجود
- تطبيق Android مبني بـ Kotlin وJetpack Compose. بدأت إعادة تصميم الواجهة بلوحة رئيسية عربية RTL جديدة وتنقّل سفلي محدّث، مع إعادة استخدام مكوّنات القراءة والرسم البياني والبيانات الحالية.
- سجلات للقراءات والوجبات والأدوية والنشاط والنوم والأعراض والتحاليل والمواعيد.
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
- Android application built with Kotlin and Jetpack Compose. The Arabic RTL home dashboard and bottom navigation have started a visual refresh while reusing the existing glucose and data components.
- Local glucose, meal, medication, activity, sleep, symptom, lab, and appointment records.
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
