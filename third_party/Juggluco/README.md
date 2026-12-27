# Juggluco Libre 3 upstream source

## العربية

هذا المجلد يسجل مصدر محرك Libre 3 الذي اختير لدراسته ودمجه في سُكّري.

- المشروع الأصلي: https://github.com/j-kaltes/Juggluco
- النسخة المثبتة للمراجعة: `81f59687334771a44a6e348994f95f0065a671b5` (Juggluco 12.0.4)
- المطوّر وحقوق المصدر: Jaap Korthals Altes
- الترخيص: GNU GPL version 3 or (at your option) any later version
- ملف الترخيص محفوظ هنا وفي جذر المستودع.

**مهم:** هذا المجلد لا يحتوي بعد على ملفات محرك BLE نفسها، ولا يعني أن التطبيق أصبح يتصل بالحساس. لم ننسخ ملفات المصدر أو المكتبات الثنائية إلى التطبيق؛ لأن مشروع Juggluco الحالي هو تطبيق Android متكامل وليس مكتبة Android مستقلة جاهزة للربط. راجع `docs/LIBRE3_DIRECT_INTEGRATION.md` قبل أي استيراد.

## English

This directory records the upstream Libre 3 engine selected for the Sukkari integration review.

- Upstream project: https://github.com/j-kaltes/Juggluco
- Pinned review revision: `81f59687334771a44a6e348994f95f0065a671b5` (Juggluco 12.0.4)
- Upstream author/copyright holder: Jaap Korthals Altes
- License: GNU GPL version 3 or (at your option) any later version
- The license text is preserved here and at the repository root.

**Important:** The BLE engine source files are not vendored here yet, and this does not mean Sukkari can connect to a sensor. No upstream source files or binary libraries have been copied into the app. The current Juggluco Common module is a full Android application, not a drop-in Android library. See `docs/LIBRE3_DIRECT_INTEGRATION.md` before importing any code.
