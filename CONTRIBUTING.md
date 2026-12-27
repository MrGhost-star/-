# المساهمة في Sukkari | Contributing to Sukkari

## العربية

### قاعدة التوثيق الإلزامية
- أي ميزة جديدة أو تغيير يراه المستخدم يجب أن يحدّث `README.md` دائمًا.
- يُكتب التحديث في README بالعربية أولًا ثم الإنجليزية، مع تطابق المعنى وعدم ادعاء ميزة غير منفذة.
- عند تغيير حالة ميزة أو إضافة/إزالة دعم، حدّث `docs/PROJECT_STATUS.md` و`CHANGELOG.md`.
- عند تغيير تخزين البيانات أو الصلاحيات أو استقبال البيانات الخارجية أو النسخ الاحتياطي أو التشفير، حدّث `docs/SECURITY.md` أيضًا.
- لا تضع في README أي ادعاء عن اختبار جهاز أو حساس لم يتم تنفيذه فعليًا.

### قواعد سلامة البيانات والصحة
- لا تنشئ قراءات سكر تجريبية في المسار الإنتاجي ولا تعرض بيانات قديمة على أنها مباشرة.
- احتفظ بمصدر القراءة ووقت القياس ووقت الاستلام بشكل منفصل.
- لا تحسب TIR/GMI من بيانات غير معروفة المصدر أو من قراءات يدوية متباعدة.
- لا تقترح تغيير دواء أو جرعة ولا تستبدل تعليمات الطبيب.
- لا تضف بروتوكول حساس خاصًا أو تتجاوز التشفير أو المصادقة.

### الاختبارات
- أضف اختبار تراجع لكل خطأ تم إصلاحه.
- شغّل `./gradlew :app:testDebugUnitTest` و`./gradlew :app:assembleDebug` قبل فتح Pull Request.
- اختبارات Robolectric لا تستبدل اختبار BLE والتنبيهات والخلفية على هاتف حقيقي.

### الأمان والخصوصية
- لا ترفع سجلات حقيقية أو تقارير طبية أو نسخًا احتياطية أو مفاتيح توقيع.
- لا تضف API keys أو كلمات مرور إلى Git.
- لا تفعّل الترحيل المدمر لقاعدة البيانات.
- اختبر الاستعادة من نسخة احتياطية على قاعدة اختبار قبل تغيير صيغة النسخ.

## English

### Mandatory documentation policy
- Every user-visible feature or behavior change must update `README.md`.
- Write the README update in Arabic first, then English, keeping the meaning aligned and never claiming an unimplemented feature.
- When feature status or support changes, update `docs/PROJECT_STATUS.md` and `CHANGELOG.md`.
- When storage, permissions, external data intake, backup, or encryption changes, also update `docs/SECURITY.md`.
- Never claim that a device or sensor has been tested unless the real test was performed.

### Data and health-safety rules
- Do not create synthetic glucose readings in production paths or present stale readings as live.
- Keep measurement source, measurement time, and receipt time distinct.
- Do not calculate TIR/GMI from unknown-source data or sparse manual records.
- Never suggest changing a medication or dose, and never replace clinician instructions.
- Do not reverse engineer private sensor protocols or bypass encryption/authentication.

### Tests
- Add a regression test for every fixed bug.
- Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug` before opening a pull request.
- Robolectric tests do not replace real-device Bluetooth, alerts, and background-operation testing.

### Security and privacy
- Never upload real health records, medical reports, backups, or signing keys.
- Never commit API keys or passwords.
- Never enable destructive database migrations.
- Test backup restore against a test database before changing the backup format.
