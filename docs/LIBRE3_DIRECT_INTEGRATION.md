# دمج اتصال Libre 3 المباشر داخل سُكّري | Direct Libre 3 integration

## العربية

### الحالة الحالية

- تم اختيار مصدر Android مفتوح المصدر يحتوي على استقبال Libre 3 عبر Bluetooth: [Juggluco](https://github.com/j-kaltes/Juggluco).
- تم تثبيت نسخة المراجعة على commit `81f59687334771a44a6e348994f95f0065a671b5` (Juggluco 12.0.4).
- تم اعتماد ترخيص المستودع GPL-3.0-or-later وحفظ نص الترخيص وإشعار المصدر.
- **لم يتم بعد نقل محرك BLE إلى تطبيق سُكّري أو تشغيله.** لا تعرض الواجهة حالة اتصال مباشر، ولا تُعد هذه الدفعة دعمًا فعليًا لقراءات Libre 3 المستقلة.
- يستمر جسر Juggluco المحلي الحالي كمسار استقبال اختياري إلى أن يكتمل الدمج والاختبار.

### لماذا لا ننسخ ملفًا واحدًا؟

ملف `Libre3GattCallback.java` ليس محركًا مستقلًا. فهو يرث من `SuperGattCallback` ويعتمد على خدمات Bluetooth وطبقات الحالة والتخزين في Juggluco، وعلى واجهات JNI في `Natives.java`، وملفات أصلية C/C++ ضمن `Common/src/main/cpp/libre3`. كما أن وحدة `Common` الحالية مُعرّفة كـ Android application وليست Android library قابلة للإضافة مباشرة إلى مشروع سُكّري.

تعليمات بناء upstream تشير كذلك إلى مكتبات ثنائية إضافية تُستخرج من APK. لن نضمّن تلك المكتبات أو أي مفاتيح/بيانات اعتماد قبل التحقق من مصدرها وشروط إعادة توزيعها. إضافة ملف Java وحده سيعطي كودًا غير مكتمل ولن ينتج قراءات حقيقية.

### خطة الدمج التنفيذية

1. استخراج طبقة نقل GATT اللازمة لـ Libre 3 فقط، مع حفظ إشعارات حقوق النشر والترخيص لكل ملف منقول.
2. فصل المصادقة والتشفير ومعالجة الحزم في مكتبة أصلية مستقلة، ثم بناء المكتبة للمعماريات المدعومة (بدءًا من arm64-v8a).
3. ربط المحرك بخدمة Android داخل سُكّري، مع حالات منفصلة: اكتشاف، اتصال GATT، مصادقة، انتظار أول قراءة، متصل، بيانات قديمة، انقطاع، وخطأ.
4. تمرير القراءات بعد التحقق منها إلى مخزن قراءات الحساس فقط، مع منع تكرارها وحفظ توقيتها ومصدرها. تبقى القراءات اليدوية والمستوردة منفصلة.
5. كتابة اختبارات للحزم وحالات الاتصال وإعادة الاتصال، ثم التحقق على هاتف فعلي وحساس Libre 3 قبل تعطيل الجسر الخارجي.

### حماية الحساس والبيانات

- لا يوقف التطبيق تطبيق Abbott أو Juggluco تلقائيًا ولا ينتزع جلسة الحساس تلقائيًا.
- انتقال الحساس بين التطبيقات قد يغيّر الطرف الذي يستقبل BLE؛ يجب توضيح ذلك للمستخدم قبل أي تجربة نقل.
- لا تُستخدم قراءات قديمة على أنها مباشرة، ولا تُنشأ قراءات تجريبية أو مشتقة لتبدو كأنها واردة من الحساس.
- يظل التحقق بأداة القياس المناسبة مطلوبًا عند عدم توافق الأعراض مع القراءة، ولا يُعتمد على نسخة تطوير غير مختبرة لاتخاذ قرارات علاجية.

## English

### Current status

- Selected an Android open-source upstream project that implements Libre 3 Bluetooth reception: [Juggluco](https://github.com/j-kaltes/Juggluco).
- Pinned the reviewed revision to commit `81f59687334771a44a6e348994f95f0065a671b5` (Juggluco 12.0.4).
- Adopted GPL-3.0-or-later for this repository and preserved the license and upstream attribution.
- **The BLE engine has not yet been ported into Sukkari or run by the app.** The UI must not report a direct sensor connection, and this change is not real standalone Libre 3 support.
- The existing optional local Juggluco bridge remains available until the direct engine is integrated and validated.

### Why a single-file copy is insufficient

`Libre3GattCallback.java` is not a standalone engine. It extends `SuperGattCallback`, relies on Juggluco Bluetooth/lifecycle/storage classes, calls JNI methods in `Natives.java`, and requires native C/C++ code under `Common/src/main/cpp/libre3`. Upstream's `Common` module is configured as an Android application, not a drop-in Android library.

Upstream build instructions also mention additional binary libraries extracted from an APK. Those libraries will not be bundled until their provenance and redistribution terms are verified. Copying one Java callback would leave unresolved dependencies and would not produce real glucose readings.

### Implementation plan

1. Extract only the required Libre 3 GATT transport while preserving every upstream copyright and license notice.
2. Isolate authentication, cryptography, and packet processing into a native library, initially targeting arm64-v8a.
3. Connect it to an in-app Android service with explicit discovery, GATT connection, authentication, awaiting-first-reading, connected, stale, disconnected, and error states.
4. Pass validated records to the sensor-only data path, preserving timestamps and deduplicating packets. Manual and imported records remain separate.
5. Add packet/state/reconnect tests and validate with a physical Libre 3 sensor before disabling the external bridge.

### Sensor and data safety

- Sukkari will not automatically stop Abbott or Juggluco, or take over an active sensor session.
- Switching BLE receivers can change which app receives sensor data; users must be warned before any handover attempt.
- Stale values must never be shown as live, and synthetic values must never be represented as sensor readings.
- An unvalidated development build must not be relied upon for treatment decisions.
