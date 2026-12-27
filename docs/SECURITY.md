# الأمان والخصوصية | Security & Privacy

## العربية

### المبادئ
- بيانات الصحة شديدة الحساسية؛ لا ترفع قاعدة بيانات أو نسخة احتياطية أو تقريرًا طبيًا إلى GitHub.
- لا تحفظ مفاتيح API أو كلمات المرور أو مفاتيح توقيع Android في المستودع.
- النسخ الاحتياطية V2 تستخدم PBKDF2-HMAC-SHA256 وAES-256-GCM، وتشمل جداول Room الثمانية عشر ومعرّفاتها وروابط سجلات الأدوية، وتُستعاد داخل معاملة ذرية واحدة. ما زال فك تشفير النسخ القديمة V1 مدعومًا.
- PIN الجديد يستخدم PBKDF2-HMAC-SHA256 مع ملح عشوائي لكل PIN؛ وتظل الهاشات القديمة قابلة للتحقق حتى يغيّر المستخدم PIN.
- النسخة الاحتياطية لا تشمل إعدادات DataStore بعد؛ لذلك لا تعدّها نسخة كاملة لإعدادات الجهاز.
- قاعدة Room في هذه النسخة لا تستخدم SQLCipher بعد. عزل Android للتطبيق ليس بديلًا عن تشفير قاعدة البيانات.
- PIN المحلي ليس بديلًا عن تشفير التخزين أو قفل الجهاز.
- لا توجد مشاركة عائلية سحابية في النسخة الحالية.

### متطلبات قبل إصدار إنتاج
1. تشفير قاعدة البيانات بمفتاح عشوائي مغلف بواسطة Android Keystore، مع ترحيل آمن للبيانات القديمة.
2. حماية مستقبلات البث والتحقق من حزمة المرسل وهوية التوقيع حيث يدعم النظام ذلك.
3. استيراد CSV لا يقبل سجلًا دون وقت قياس صالح ولا يخترع أوقاتًا.
4. استعادة النسخ الاحتياطية تتم ذريًا وتشمل كل جداول Room ومعرفاتها وعلاقاتها؛ يجب إضافة إعدادات DataStore إلى النسخ في مرحلة لاحقة.
5. مراجعة أذونات الإشعارات والنسخ الاحتياطي ومشاركة الملفات.
6. اختبار أمني وميداني قبل توزيع نسخة إنتاج.

لا تنشر تفاصيل ثغرة أو بيانات مستخدم في Issue عام. أبلغ مالك المستودع بشكل خاص ومن دون إرفاق بيانات صحية حقيقية.

## English

### Principles
- Health records are sensitive. Never upload a database, backup, or medical report to GitHub.
- Never commit API keys, passwords, or Android signing keys.
- V2 encrypted backups use PBKDF2-HMAC-SHA256 and AES-256-GCM. They include all 18 Room tables, row IDs, and medication-log relationships, and restore atomically in one Room transaction. V1 backups remain readable.
- New PIN hashes use PBKDF2-HMAC-SHA256 with a per-PIN random salt; legacy hashes remain verifiable until the user changes their PIN.
- DataStore preferences are not included yet; a backup does not currently reproduce every device/app preference.
- The current Room database is not protected with SQLCipher. Android app sandboxing is not a substitute for database encryption.
- A local PIN is not a substitute for encrypted storage or device security.
- Cloud family sharing is not implemented.

### Before a production release
1. Encrypt the database with a random key wrapped by Android Keystore and safely migrate existing data.
2. Protect exported broadcast receivers and validate sender identity where supported.
3. Reject CSV rows without valid measurement timestamps; never invent timestamps.
4. Keep backup restore atomic and include all Room tables, IDs, and relationships; add DataStore preferences in a later backup schema version.
5. Review notification, backup, and file-sharing permissions.
6. Complete security and real-device testing.

Report vulnerabilities privately to the repository owner. Do not attach real health records to public issues.


## تكامل Libre 3 / Juggluco | Libre 3 / Juggluco integration

### العربية
- يعتمد فرع الدمج الحالي على خطة لفصل محرك Libre 3 من مصدر Android مفتوح المصدر مرخّص GPL-3.0-or-later. لم تُنسخ ملفات المحرك أو المكتبات الثنائية إلى APK في هذه المرحلة.
- لا توجد مفاتيح مصادقة أو بيانات حساب LibreView أو بيانات حساسات مخزنة في المستودع.
- لا ينفّذ التطبيق نقل ملكية جلسة الحساس أو إيقاف Abbott/Juggluco تلقائيًا. أي انتقال لاحق إلى اتصال BLE مباشر يجب أن يكون واضحًا للمستخدم وبموافقته.
- لا يُسمح بتسجيل حزم المصادقة أو المفاتيح أو مواد التشفير أو قيم BLE الحساسة في السجلات. يجب تنقيح السجلات قبل مشاركتها.
- تبقى قراءات الجسر الحالي محلية، ويجب الحفاظ على فصل قراءات الحساس عن القياسات اليدوية والمستوردة.
- يجب مراجعة مصدر وترخيص أي مكتبة ثنائية أو SDK خارجي قبل تضمينه في APK؛ لا تستخدم ملفات مأخوذة من APK لمجرد أن upstream يذكرها في تعليمات البناء.

### English
- This integration branch tracks a plan to isolate the Libre 3 engine from an Android open-source project licensed GPL-3.0-or-later. No engine source files or binary libraries have been copied into the APK at this stage.
- No authentication keys, LibreView account credentials, or sensor secrets are stored in this repository.
- The app does not automatically transfer sensor-session ownership or stop Abbott/Juggluco. Any future BLE handover must be explicit and user-authorized.
- Authentication packets, keys, cryptographic material, and sensitive BLE values must not be written to logs. Logs must be sanitized before sharing.
- Existing bridge readings remain local, and sensor readings must stay separate from manual/imported readings.
- Provenance and redistribution terms for every external binary library or SDK must be reviewed before bundling it; do not copy APK-extracted files solely because upstream build notes mention them.
