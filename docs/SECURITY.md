# الأمان والخصوصية | Security & Privacy

## العربية

### المبادئ
- بيانات الصحة شديدة الحساسية؛ لا ترفع قاعدة بيانات أو نسخة احتياطية أو تقريرًا طبيًا إلى GitHub.
- لا تحفظ مفاتيح API أو كلمات المرور أو مفاتيح توقيع Android في المستودع.
- ملفات النسخ الاحتياطي المصدّرة تستخدم PBKDF2-HMAC-SHA256 وAES-256-GCM.
- قاعدة Room في هذه النسخة لا تستخدم SQLCipher بعد. عزل Android للتطبيق ليس بديلًا عن تشفير قاعدة البيانات.
- PIN المحلي ليس بديلًا عن تشفير التخزين أو قفل الجهاز.
- لا توجد مشاركة عائلية سحابية في النسخة الحالية.

### متطلبات قبل إصدار إنتاج
1. تشفير قاعدة البيانات بمفتاح عشوائي مغلف بواسطة Android Keystore، مع ترحيل آمن للبيانات القديمة.
2. حماية مستقبلات البث والتحقق من حزمة المرسل وهوية التوقيع حيث يدعم النظام ذلك.
3. استيراد CSV لا يقبل سجلًا دون وقت قياس صالح ولا يخترع أوقاتًا.
4. استعادة النسخ الاحتياطية تتم ذريًا وتشمل كل الجداول والمعرفات والعلاقات.
5. مراجعة أذونات الإشعارات والنسخ الاحتياطي ومشاركة الملفات.
6. اختبار أمني وميداني قبل توزيع نسخة إنتاج.

لا تنشر تفاصيل ثغرة أو بيانات مستخدم في Issue عام. أبلغ مالك المستودع بشكل خاص ومن دون إرفاق بيانات صحية حقيقية.

## English

### Principles
- Health records are sensitive. Never upload a database, backup, or medical report to GitHub.
- Never commit API keys, passwords, or Android signing keys.
- Exported backups use PBKDF2-HMAC-SHA256 and AES-256-GCM.
- The current Room database is not protected with SQLCipher. Android app sandboxing is not a substitute for database encryption.
- A local PIN is not a substitute for encrypted storage or device security.
- Cloud family sharing is not implemented.

### Before a production release
1. Encrypt the database with a random key wrapped by Android Keystore and safely migrate existing data.
2. Protect exported broadcast receivers and validate sender identity where supported.
3. Reject CSV rows without valid measurement timestamps; never invent timestamps.
4. Make backup restore atomic and include all tables, IDs, and relationships.
5. Review notification, backup, and file-sharing permissions.
6. Complete security and real-device testing.

Report vulnerabilities privately to the repository owner. Do not attach real health records to public issues.
