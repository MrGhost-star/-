package com.example.data.reference

enum class KnowledgeRepository(val labelAr: String, val shortLabel: String) {
    MOH("وزارة الصحة - MOH", "MOH"),
    SFDA("الغذاء والدواء - SFDA", "SFDA"),
    VERIFIED_QA("الإجابات الموثقة", "موثقة"),
}

enum class ConnectivityTier(val labelAr: String) {
    OFFLINE_CORE("أساسية دون إنترنت"),
    UPDATABLE("متغيرة قابلة للتحديث"),
    REQUIRES_CONNECTION("تحتاج اتصالًا"),
}

enum class VerificationStatus(val labelAr: String) {
    VERIFIED("موثقة"),
    HISTORICAL("تاريخية - راجع النشرة"),
    NEEDS_REVIEW("تحتاج مراجعة"),
}

data class HealthArticle(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val body: String,
    val sourceName: String,
    val sourceUrl: String,
    val lastReviewed: String,
    val keywords: List<String>,
    val recordId: String = id,
    val repository: KnowledgeRepository = KnowledgeRepository.MOH,
    val sourceDate: String = lastReviewed,
    val lastVerified: String = "2026-12-26",
    val version: String = "1.0",
    val verificationStatus: VerificationStatus = VerificationStatus.VERIFIED,
    val connectivityTier: ConnectivityTier = ConnectivityTier.OFFLINE_CORE,
    val questionAr: String = "",
)

data class PendingLibrarySource(
    val title: String,
    val authority: String,
    val reason: String,
)

data class FollowUpRoutineItem(
    val frequencyLabel: String,
    val itemTitle: String,
    val note: String,
)

data class DiagnosticThresholdRow(
    val testName: String,
    val normalValue: String,
    val prediabetesValue: String,
    val diabetesValue: String,
)

object HealthLibraryData {
    const val REFERENCE_DATE_AR = "26 ديسمبر 2026"
    const val REFERENCE_DATE_ISO = "2026-12-26"

    // Dedicated SFDA alert metadata for FreeStyle Libre 3 app (honest & scoped)
    const val LIBRE3_ALERT_NUMBER = "SA-18-10-26-1594"
    const val LIBRE3_ALERT_REPORT = "WU2645"
    const val LIBRE3_ALERT_PUBLISHED = "1 نوفمبر 2026"
    const val LIBRE3_ALERT_PERIOD = "25–31 أكتوبر 2026"
    const val LIBRE3_ALERT_DEVICE = "FreeStyle Libre 3 app"
    const val LIBRE3_ALERT_MANUFACTURER = "Abbott Laboratories Inc."
    const val LIBRE3_ALERT_REPRESENTATIVE = "Mediserv"
    const val LIBRE3_ALERT_URL = "https://www.sfda.gov.sa/ar/warnings"

    val categories = listOf(
        "الكل",
        "أساسيات السكري",
        "القياسات والتشخيص",
        "الانخفاض والطوارئ",
        "الارتفاع وأيام المرض",
        "المضاعفات والمتابعة",
        "التغذية والصيام",
        "الأدوية والسلامة",
        "الحساسات والأجهزة",
        "التحليلات والمفاهيم",
    )

    val diagnosticReferenceTable = listOf(
        DiagnosticThresholdRow(
            testName = "سكر الصائم المخبري (FPG)",
            normalValue = "أقل من 100 ملغ/ديسيلتر",
            prediabetesValue = "100 – 125 ملغ/ديسيلتر",
            diabetesValue = "126 ملغ/ديسيلتر أو أكثر",
        ),
        DiagnosticThresholdRow(
            testName = "اختبار تحمل الجلوكوز 75 جم (OGTT)",
            normalValue = "أقل من 140 ملغ/ديسيلتر",
            prediabetesValue = "140 – 199 ملغ/ديسيلتر",
            diabetesValue = "200 ملغ/ديسيلتر أو أكثر",
        ),
        DiagnosticThresholdRow(
            testName = "السكر التراكمي المخبري (HbA1c)",
            normalValue = "أقل من 5.7%",
            prediabetesValue = "5.7% – 6.4%",
            diabetesValue = "6.5% أو أكثر",
        ),
    )

    val followUpRoutine = listOf(
        FollowUpRoutineItem(
            frequencyLabel = "يوميًا",
            itemTitle = "فحص القدمين ومراجعة القراءات والأدوية",
            note = "تأكد من سلامة الجلد وبين الأصابع، وتناول الأدوية حسب خطة الطبيب، وراجع قراءاتك اليومية.",
        ),
        FollowUpRoutineItem(
            frequencyLabel = "أسبوعيًا",
            itemTitle = "مراجعة أنماط الأسبوع والنشاط البدني",
            note = "لاحظ أوقات الارتفاع أو الهبوط المتكرر ومدى انتظام النشاط البدني والوجبات.",
        ),
        FollowUpRoutineItem(
            frequencyLabel = "شهريًا",
            itemTitle = "تقييم الوزن ومراجعة المستلزمات والبطاقة الصحية",
            note = "راقب تغيّرات الوزن، وتفقد صلاحية شرائط القياس والأنسولين أو الحساسات.",
        ),
        FollowUpRoutineItem(
            frequencyLabel = "كل 3 أشهر",
            itemTitle = "السكر التراكمي (HbA1c) ومراجعة الخطة العلاجية",
            note = "تُحدَّد الوتيرة الدقيقة مع الطبيب، وغالبًا ما يُعاد كل 3 أشهر عند تعديل الخطة أو عدم استقرار القراءات.",
        ),
        FollowUpRoutineItem(
            frequencyLabel = "كل 6 أشهر",
            itemTitle = "فحص الفم والأسنان ومتابعة الطبيب",
            note = "يساعد الفحص الدوري على الوقاية من التهابات اللثة المرتبطة بارتفاع السكر.",
        ),
        FollowUpRoutineItem(
            frequencyLabel = "سنويًا",
            itemTitle = "فحص قاع العين، وظائف الكلى (الألبومين والكرياتينين)، الدهون، الأعصاب والقدم",
            note = "جدول إرشادي عام قابل للتخصيص مع طبيبك وليس إلزاميًا بالوتيرة نفسها لكل مريض.",
        ),
    )

    val pendingSources = listOf(
        PendingLibrarySource(
            title = "دليل التغذية لمرضى السكري (الرابط المختصر)",
            authority = "وزارة الصحة السعودية (MOH)",
            reason = "لم يُستخرج النص الكامل وتتحقق بنوده محليًا بعد.",
        ),
        PendingLibrarySource(
            title = "ملف PDF الكامل لدليل مضاعفات السكري",
            authority = "وزارة الصحة السعودية (MOH)",
            reason = "تم توثيق المحاور الثمانية من الملخص التعريفي فقط، بينما النص الكامل للـ PDF قيد الجمع.",
        ),
        PendingLibrarySource(
            title = "دليل خدمات مرضى السكري في المراكز والمستشفيات",
            authority = "وزارة الصحة السعودية (MOH)",
            reason = "معلومات متغيرة حسب المنشأة ولم يتم جمع نسختها المحدّثة بعد.",
        ),
        PendingLibrarySource(
            title = "النشرات الدوائية الكاملة داخل نظام SDI",
            authority = "الهيئة العامة للغذاء والدواء (SFDA)",
            reason = "لا تتوفر واجهة API عامة للتنزيل الجماعي للنشرات الكاملة، لذا تُراجع الأدوية فرديًا عند الاتصال.",
        ),
        PendingLibrarySource(
            title = "سجل الاستدعاءات والسحوبات الدوائية الكامل",
            authority = "الهيئة العامة للغذاء والدواء (SFDA)",
            reason = "يتغير بشكل دوري ومستمر؛ لا يُعرض إلا ما تم التحقق منه بتاريخ مرجعي واضح.",
        ),
        PendingLibrarySource(
            title = "التفاصيل الفنية الكاملة لإنذار SA-18-10-26-1594",
            authority = "الهيئة العامة للغذاء والدواء (SFDA)",
            reason = "التقرير الأسبوعي WU2645 يذكر رقم الإنذار والمنتج والشركة فقط دون تفاصيل السبب أو الإصدارات المتأثرة.",
        ),
        PendingLibrarySource(
            title = "النشرات المعتمدة الكاملة لجميع الأجهزة الطبية والحساسات",
            authority = "الهيئة العامة للغذاء والدواء (SFDA)",
            reason = "قيد الجمع والتحقق؛ يجب الرجوع دائمًا لنشرة الجهاز المرفقة وتحديثات الشركة المصنعة.",
        ),
    )

    val articles: List<HealthArticle> = listOf(
        // ==================== 1. MOH — أساسيات السكري ====================
        HealthArticle(
            id = "moh_basics_general",
            recordId = "MOH-BASICS-001",
            title = "تعريف داء السكري والفرق بين أنواعه",
            category = "أساسيات السكري",
            summary = "ملخص معتمد عن تعريف السكري، دور الإنسولين، والفرق بين النوع الأول والثاني وما قبل السكري.",
            body = "داء السكري حالة مزمنة يحدث فيها ارتفاع في مستوى الجلوكوز في الدم بسبب نقص إفراز الإنسولين، أو عدم قدرة الجسم على استخدامه بفعالية، أو كليهما.\n\n" +
                "• وظيفة الإنسولين: هرمون يفرزه البنكرياس ليساعد الجلوكوز على الدخول من مجرى الدم إلى خلايا الجسم لإنتاج الطاقة.\n" +
                "• النوع الأول: مرض مناعي ذاتي يتوقف فيه البنكرياس عن إنتاج الإنسولين أو ينتج كمية ضئيلة جدًا، ويحتاج المريض إلى الإنسولين يوميًا.\n" +
                "• النوع الثاني: الأكثر شيوعًا، حيث تقاوم الخلايا عمل الإنسولين أو يقل إنتاجه تدريجيًا؛ يرتبط بعوامل وراثية ونمط الحياة.\n" +
                "• ما قبل السكري: ارتفاع مستويات الجلوكوز أعلى من الطبيعي ولكن دون حد تشخيص السكري؛ ويمثل فرصة مهمة للوقاية بتعديل نمط الحياة تحت إشراف طبي.\n\n" +
                "أعراض شائعة تستدعي التقييم الطبي: العطش الشديد، كثرة التبول، الجوع المستمر، التعب، فقدان الوزن غير المبرر، وضبابية الرؤية.",
            sourceName = "وزارة الصحة السعودية (MOH) — بوابة التوعية الصحية بالسكري",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.0",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما الفرق بين أنواع السكري وما وظيفة الإنسولين؟",
            keywords = listOf("سكري", "السكري", "النوع الأول", "النوع الثاني", "ما قبل السكري", "انسولين", "إنسولين", "تعريف", "أعراض", "انواع"),
        ),
        HealthArticle(
            id = "moh_risk_control",
            recordId = "MOH-BASICS-002",
            title = "عوامل الخطورة والتحكم في السكري",
            category = "أساسيات السكري",
            summary = "العوامل المؤثرة في الإصابة بالسكري وأركان المتابعة اليومية للتحكم به.",
            body = "أبرز عوامل الخطورة للسكري من النوع الثاني:\n" +
                "• التاريخ العائلي للإصابة بالسكري.\n" +
                "• زيادة الوزن أو السمنة وقلة النشاط البدني.\n" +
                "• ارتفاع ضغط الدم أو اضطراب الدهون.\n" +
                "• التقدم في العمر أو تاريخ سكري الحمل.\n\n" +
                "أركان التحكم بالسكري:\n" +
                "1. نظام غذائي متوازن يراعي توزيع الكربوهيدرات.\n" +
                "2. نشاط بدني منتظم بما يناسب الحالة الصحية.\n" +
                "3. الالتزام بالأدوية أو الإنسولين حسب خطة الطبيب دون تعديل ذاتي.\n" +
                "4. متابعة قراءات السكر المنزلية والفحوصات الدورية.\n" +
                "5. العناية بالقدمين والعيون والأسنان وتجنب التدخين.",
            sourceName = "وزارة الصحة السعودية (MOH) — التحكم في السكري وعوامل الخطورة",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.0",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما عوامل الخطورة وكيف أتحكم بالسكري؟",
            keywords = listOf("عوامل الخطورة", "الوقاية", "التحكم", "وراثة", "سمنة", "وزن", "متابعة", "تحكم"),
        ),

        // ==================== 2. MOH — القياسات والتشخيص ====================
        HealthArticle(
            id = "moh_diag_vs_targets",
            recordId = "MOH-DIAG-001",
            title = "الفرق بين القيم التشخيصية والأهداف اليومية",
            category = "القياسات والتشخيص",
            summary = "جداول تشخيص السكري وما قبل السكري وتحذير مهم بعدم استخدامها لتقييم قراءات الوجبات اليومية.",
            body = "تنبيه جوهري من سُكّري: الأرقام التالية هي **حدود تشخيصية مخبرية** تُستخدم فقط في المختبر لتشخيص السكري أو ما قبل السكري، وليست أهدافًا يومية شخصية لمريض السكري:\n\n" +
                "• سكر الصائم المخبري (FPG):\n" +
                "  - طبيعي: أقل من 100 ملغ/ديسيلتر\n" +
                "  - ما قبل السكري: 100 – 125 ملغ/ديسيلتر\n" +
                "  - سكري: 126 ملغ/ديسيلتر أو أكثر\n\n" +
                "• اختبار تحمل الجلوكوز 75 جم (OGTT) بعد ساعتين:\n" +
                "  - طبيعي: أقل من 140 ملغ/ديسيلتر\n" +
                "  - ما قبل السكري: 140 – 199 ملغ/ديسيلتر\n" +
                "  - سكري: 200 ملغ/ديسيلتر أو أكثر\n\n" +
                "• السكر التراكمي المخبري (HbA1c):\n" +
                "  - طبيعي: أقل من 5.7%\n" +
                "  - ما قبل السكري: 5.7% – 6.4%\n" +
                "  - سكري: 6.5% أو أكثر\n\n" +
                "مهم جدًا:\n" +
                "• لا يُقارَن قياس سكر عادي بعد وجبة منزلية بحدود اختبار تحمل الجلوكوز 75 جم المخبري.\n" +
                "• لا يُعتمد على قراءة منزلية واحدة لتشخيص السكري أو استبعاده.\n" +
                "• الأهداف اليومية (قبل الأكل وبعده) يحددها طبيبك حسب عمرك ونوع السكري والأدوية والحمل أو الأمراض المصاحبة.",
            sourceName = "وزارة الصحة السعودية (MOH) — قياسات وقيم تشخيص السكري",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.0",
            repository = KnowledgeRepository.VERIFIED_QA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "هل أرقام التشخيص هي نفسها أهدافي اليومية؟",
            keywords = listOf("تشخيص", "تحمل الجلوكوز", "ogtt", "صائم", "100", "126", "140", "200", "ما قبل السكري", "هدف", "أهداف", "طبيعي", "تراكمي", "6.5", "5.7"),
        ),
        HealthArticle(
            id = "moh_home_meter",
            recordId = "MOH-MEAS-002",
            title = "أساسيات القياس بجهاز السكر المنزلي",
            category = "القياسات والتشخيص",
            summary = "إرشادات استخدام جهاز القياس المنزلي بأمان وفهم الفروق المحتملة مع الحساس.",
            body = "للحصول على قراءة منزلية دقيقة:\n" +
                "• اغسل يديك بالماء والصابون وجففهما جيدًا قبل الوخز لتفادي بقايا السكر على الجلد.\n" +
                "• تأكد من تاريخ صلاحية الشرائط وحفظها داخل علبتها مغلقة بعيدًا عن الحرارة والرطوبة.\n" +
                "• دوّن توقيت القراءة (صائم، قبل وجبة، بعد وجبة بساعتين، قبل النوم) حتى يسهل على طبيبك قراءة السجل.\n" +
                "• عند ظهور أعراض لا تتطابق مع قراءة الحساس (CGM)، يُنصح بالتحقق بجهاز القياس المنزلي (دم شعري) وفق نشرة الحساس.\n" +
                "• الجهاز المنزلي للمتابعة الشخصية وليس أداة لتشخيص السكري من قراءة منفردة.",
            sourceName = "وزارة الصحة السعودية (MOH) — جهاز قياس السكر المنزلي",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.1",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "كيف أستخدم جهاز قياس السكر المنزلي بدقة؟",
            keywords = listOf("جهاز قياس", "شرائط", "منزلي", "وخز", "دقة", "اصبع", "إصبع", "قراءة"),
        ),

        // ==================== 3. MOH — الانخفاض والطوارئ ====================
        HealthArticle(
            id = "moh_hypo_15_15",
            recordId = "MOH-HYPO-001",
            title = "انخفاض السكر وقاعدة 15-15 والطوارئ",
            category = "الانخفاض والطوارئ",
            summary = "الأعراض، خطوات قاعدة 15-15 للشخص الواعي، والتعامل مع فقدان الوعي أو الأطفال.",
            body = "يُعد انخفاض سكر الدم (غالبًا أقل من 70 ملغ/ديسيلتر أو حسب الحد المحدد من طبيبك) حالة تستوجب التصرف الفوري.\n\n" +
                "أعراض شائعة: تعرّق بارد، رجفة، دوخة، خفقان قلب، جوع مفاجئ، صداع، صعوبة تركيز.\n\n" +
                "قاعدة 15-15 للشخص الواعي القادر على البلع:\n" +
                "1. تناول 15 جرامًا من سكر سريع الامتصاص (مثل: نصف كوب عصير أو مشروب غازي غير دايت، أو ملعقة طعام عسل/سكر، أو أقراص الجلوكوز حسب التعليمات).\n" +
                "2. انتظر 15 دقيقة ثم أعد قياس السكر بجهاز القياس المنزلي.\n" +
                "3. إذا ظل السكر منخفضًا (أقل من 70 ملغ/ديسيلتر) كرر الخطوة نفسها.\n" +
                "4. بعد عودة القراءة للمستوى الآمن، تناول وجبة خفيفة إذا كانت وجبتك الرئيسية بعد أكثر من ساعة.\n\n" +
                "تحذير طارئ — فقدان الوعي أو عدم القدرة على البلع:\n" +
                "• لا تعطِ الشخص أي طعام أو شراب عن طريق الفم إطلاقًا.\n" +
                "• اتصل فورًا بالهلال الأحمر (997) أو الطوارئ الموحدة (911) واستخدم الجلوكاجون فقط إن كان موصوفًا وتم تدريب المرافق عليه.\n\n" +
                "للأطفال: قد تختلف كمية السكر السريع المناسبة حسب العمر والوزن، لذا تُطبَّق خطة طبيب الأطفال المعتمدة.",
            sourceName = "وزارة الصحة السعودية (MOH) — التعامل مع انخفاض السكر",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.1",
            repository = KnowledgeRepository.VERIFIED_QA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "كيف أتصرف لو نزل السكر (قاعدة 15-15)؟",
            keywords = listOf("هبوط", "انخفاض", "نزل", "15-15", "15", "رجفة", "تعرق", "دوخة", "عصير", "فقدان وعي", "غيبوبة", "جلوكاجون", "اطفال", "أطفال", "طوارئ"),
        ),

        // ==================== 4. MOH — الارتفاع والكيتونات وأيام المرض ====================
        HealthArticle(
            id = "moh_hyper_ketones",
            recordId = "MOH-HYPER-001",
            title = "ارتفاع السكر وفحص الكيتونات والحماض الكيتوني",
            category = "الارتفاع وأيام المرض",
            summary = "متى يكون ارتفاع السكر مقلقًا؟ سياق عتبة 240 ملغ/ديسيلتر وعلامات الخطر التي تستدعي الطوارئ.",
            body = "قد يرتفع سكر الدم نتيجة وجبة عالية الكربوهيدرات، نسيان دواء، قلة النشاط، التوتر، الجفاف، أو وجود عدوى/مرض.\n\n" +
                "• سياق 240 ملغ/ديسيلتر: توصي الإرشادات التوعوية عادةً بفحص الكيتونات (في البول أو الدم) عند استمرار الارتفاع فوق نحو 240 ملغ/ديسيلتر أو حسب الحد الذي حدده طبيبك، خصوصًا لمرضى النوع الأول أو أثناء المرض.\n" +
                "• علامات خطر الحماض الكيتوني السكري (DKA) التي تستلزم الطوارئ الفورية (997 / 911):\n" +
                "  - غثيان أو قيء متكرر.\n" +
                "  - ألم في البطن.\n" +
                "  - تنفس سريع أو عميق أو رائحة نفس تشبه الأسيتون.\n" +
                "  - نعاس شديد أو تشوش ذهني أو جفاف حاد.\n\n" +
                "مهم: لا تُعدّل جرعة الإنسولين أو الأدوية من تلقاء نفسك بناءً على قراءة واحدة؛ التزم بخطة التصحيح المعتمدة من طبيبك.",
            sourceName = "وزارة الصحة السعودية (MOH) — ارتفاع السكر والكيتونات",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.0",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "متى يقلقني ارتفاع السكر ومتى أفحص الكيتونات؟",
            keywords = listOf("ارتفاع", "ارتفع", "عالي", "كيتونات", "كيتون", "240", "حماض", "dka", "قيء", "اسيتون", "أسيتون", "تنفس"),
        ),
        HealthArticle(
            id = "moh_sick_days",
            recordId = "MOH-SICK-001",
            title = "دليل أيام المرض (الحمى والعدوى والقيء)",
            category = "الارتفاع وأيام المرض",
            summary = "إجراءات المتابعة أثناء المرض: المراقبة كل 4 ساعات سياقيًا، السوائل، الكيتونات، وعلامات طلب الطبيب.",
            body = "المرض أو العدوى أو الحمى يرفعان هرمونات التوتر في الجسم، مما قد يؤدي إلى ارتفاع السكر أو تقلّبه حتى لو قلّ تناول الطعام.\n\n" +
                "الخطوات الإرشادية العامة لوزارة الصحة في أيام المرض (تُخصّص مع طبيبك):\n" +
                "• المتابعة المتقاربة: راقب السكر بشكل أقرب (مثل كل 4 ساعات أو حسب خطة طبيبك).\n" +
                "• الكيتونات: افحص الكيتونات إذا استمر الارتفاع أو وُجد غثيان أو قيء، خاصة لدى مرضى النوع الأول أو مستخدمي بعض الأدوية.\n" +
                "• الترطيب: اشرب كميات منتظمة من الماء أو السوائل الخالية من السكر لمنع الجفاف.\n" +
                "• الأدوية: لا توقف أدويتك أو الإنسولين ولا تغير الجرعة ذاتيًا دون استشارة الطبيب (بعض أدوية البرد والكورتيزون قد ترفع السكر).\n" +
                "• متى تتصل بالطبيب أو 937/997: قيء أو إسهال مستمر يمنع الاحتفاظ بالسوائل، ظهور كيتونات متوسطة أو عالية، ألم بطن، صعوبة تنفس، دوخة أو تشوش ذهني، أو ارتفاع مستمر لا يستجيب لخطتك الطبية.",
            sourceName = "وزارة الصحة السعودية (MOH) — إدارة السكري في أيام المرض",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "2.0",
            repository = KnowledgeRepository.VERIFIED_QA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "كيف أتصرف لو مرضت أو أصبت بحمى؟",
            keywords = listOf("ايام المرض", "أيام المرض", "مرضت", "حمى", "سخونة", "انفلونزا", "عدوى", "قيء", "استفراغ", "اسهال", "إسهال", "sick day", "sick days"),
        ),

        // ==================== 5. MOH — المضاعفات الثمانية ====================
        HealthArticle(
            id = "moh_eight_complications",
            recordId = "MOH-COMP-001",
            title = "المضاعفات الثمانية للسكري والوقاية منها",
            category = "المضاعفات والمتابعة",
            summary = "ملخص محاور دليل «سكري بلا مضاعفات»: القلب، الدماغ، الكلى، العين، القدم، الأعصاب، الفم والأسنان، والجلد.",
            body = "يساعد ضبط السكر والضغط والدهون والمتابعة الدورية على الوقاية من مضاعفات السكري المزمنة. المحاور الثمانية الرئيسية:\n\n" +
                "1. القلب والأوعية الدموية: متابعة الضغط والكوليسترول والتوقف عن التدخين.\n" +
                "2. الدماغ (السكتات الدماغية): ضبط ضغط الدم والسكري والانتباه للأعراض المفاجئة.\n" +
                "3. الكلى: فحص البول (نسبة الألبومين) ووظائف الكلى سنويًا.\n" +
                "4. العين (اعتلال الشبكية): فحص قاع العين السنوي لدى طبيب العيون.\n" +
                "5. القدم السكرية: فحص القدمين يوميًا وتجنب المشي حافيًا وارتداء أحذية مريحة.\n" +
                "6. الأعصاب: الإبلاغ عن أي تنميل أو حرقان أو فقدان إحساس في الأطراف.\n" +
                "7. الفم والأسنان: تنظيف الأسنان بانتظام وفحص اللثة كل 6 أشهر.\n" +
                "8. الجلد: المحافظة على نظافة وترطيب الجلد ومراقبة أي جروح لا تلتئم.\n\n" +
                "ملاحظة أمانة معرفية: هذا ملخص للمحاور الثمانية؛ النص الكامل لملف PDF الخاص بدليل المضاعفات ما زال ضمن قائمة «المواد قيد الجمع والمراجعة».",
            sourceName = "وزارة الصحة السعودية (MOH) — سكري بلا مضاعفات",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.5",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما هي مضاعفات السكري الثمانية وكيف أقي نفسي منها؟",
            keywords = listOf("مضاعفات", "القلب", "الدماغ", "الكلى", "العين", "القدم", "الأعصاب", "الاسنان", "الأسنان", "الفم", "الجلد", "سكري بلا مضاعفات", "متابعة"),
        ),

        // ==================== 6. MOH — التغذية والنشاط ورمضان ====================
        HealthArticle(
            id = "moh_nutrition_activity",
            recordId = "MOH-LIFE-001",
            title = "التغذية المتوازنة والنشاط البدني لمرضى السكري",
            category = "التغذية والصيام",
            summary = "إرشادات عامة لتوازن الوجبات وممارسة النشاط البدني بأمان دون إنترنت.",
            body = "تساعد التغذية المتوازنة والنشاط المنتظم في تحسين استقرار الجلوكوز:\n" +
                "• توزيع الوجبات: احرص على تنوع الطبق (خضروات غير نشوية، بروتين معتدل، وكربوهيدرات معقدة غنية بالألياف بكميات مناسبة).\n" +
                "• النشاط البدني: المشي المنتظم أو التمارين المعتدلة تدعم حساسية الإنسولين.\n" +
                "• أمان التمرين: لا تبدأ تمرينًا شاقًا إذا شعرت بدوخة أو كان السكر غير مستقر، واحتفظ دائمًا بمصدر سريع للسكر وفق توجيه طبيبك.\n" +
                "• ترطيب الجسم: خصوصًا في أجواء المملكة الحارة، لأن الجفاف يرفع تركيز السكر.",
            sourceName = "وزارة الصحة السعودية (MOH) — نمط الحياة والنشاط البدني",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.2",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما إرشادات التغذية والرياضة اليومية لمرضى السكري؟",
            keywords = listOf("تغذية", "أكل", "اكل", "وجبات", "كربوهيدرات", "رياضة", "مشي", "نشاط", "تمرين", "ماء", "جفاف"),
        ),
        HealthArticle(
            id = "moh_ramadan_fasting",
            recordId = "MOH-FAST-001",
            title = "السكري والصيام في شهر رمضان (موسمي)",
            category = "التغذية والصيام",
            summary = "إرشادات مخصصة فقط لفترة الصيام ورمضان — لا تُطبَّق كقواعد يومية في غير الصيام.",
            body = "ملاحظة نطاق: هذه الإرشادات مخصّصة **لفترة الصيام في شهر رمضان فقط** ولا تُعمَّم كقواعد للأيام العادية.\n\n" +
                "• التقييم الطبي المسبق: استشر طبيبك قبل رمضان بفترة كافية لتقييم مدى أمان الصيام لك وتحديد خطة المتابعة.\n" +
                "• قياس السكر أثناء الصيام: لا يُفطر قياس السكر بالوخز أو الحساس، ويساعد على اكتشاف الهبوط أو الارتفاع مبكرًا.\n" +
                "• متى يجب إنهاء الصيام فورًا؟ عند حدوث هبوط في السكر أو ارتفاع شديد مصحوب بأعراض أو جفاف حاد وفق خطة طبيبك، ثم مراجعة الطبيب.\n" +
                "• لا تعدّل مواعيد أو جرعات أدويتك خلال رمضان إلا بتوجيه طبي مكتوب.",
            sourceName = "وزارة الصحة السعودية (MOH) — التوعية الصحية للصيام والسكري",
            sourceUrl = "https://www.moh.gov.sa/HealthAwareness/Campaigns/ramadan/Pages/default.aspx",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.2",
            repository = KnowledgeRepository.MOH,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما قواعد التعامل مع السكري أثناء صيام رمضان؟",
            keywords = listOf("رمضان", "صيام", "صائم في رمضان", "أصوم", "اصوم", "أفطر", "افطر", "سحور", "إفطار"),
        ),

        // ==================== 7. SFDA — الأدوية والسلامة الدوائية ====================
        HealthArticle(
            id = "sfda_sdi_registry",
            recordId = "SFDA-SDI-001",
            title = "نظام معلومات الأدوية السعودي (SDI) وقوائم التوفر",
            category = "الأدوية والسلامة",
            summary = "مصدر الهيئة الرسمي للتحقق من تسجيل الأدوية البشرية وحالة توفرها، مع توضيح محدودية البيانات المحلية.",
            body = "نظام معلومات الأدوية السعودي (SDI) التابع للهيئة العامة للغذاء والدواء (SFDA) هو المرجع الرسمي للتحقق من تسجيل الدواء، شكله الصيدلاني، ونشراته المعتمدة.\n\n" +
                "ملاحظات دقة وأمانة بيانات:\n" +
                "• أظهرت واجهة الموقع (462) صفحة لقائمة الأدوية البشرية المسجلة و(72) صفحة لقائمة الأدوية غير المتوفرة في وقت التحقق؛ هذه **أعداد صفحات واجهة وليست أعداد أدوية دقيقة**.\n" +
                "• لا تتوفر واجهة برمجية عامة (API) للتنزيل الجماعي التلقائي لكل النشرات الدوائية في SDI، لذا لا يمتلك التطبيق قاعدة شاملة أو لحظية لحالة التوفر.\n" +
                "• **تنبيه سلامة**: إذا كان دواؤك غير متوفر، لا يقترح التطبيق أبدًا بديلًا علاجيًا أو تغيير جرعة؛ راجع طبيبك أو الصيدلي المختص.",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — نظام معلومات الأدوية SDI",
            sourceUrl = "https://www.sfda.gov.sa/ar/drugs-list",
            lastReviewed = "2026-12-26",
            sourceDate = "2026-12",
            version = "1.0",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.UPDATABLE,
            questionAr = "كيف أتحقق من تسجيل أو توفر دواء في السعودية؟",
            keywords = listOf("sdi", "ادوية", "أدوية", "دواء", "غير متوفر", "بديل", "مسجل", "صفحات", "توفر", "صيدلية", "غذاء ودواء", "sfda"),
        ),
        HealthArticle(
            id = "sfda_metformin",
            recordId = "SFDA-DRUG-001",
            title = "الميتفورمين — معلومات سلامة مرجعية (SFDA)",
            category = "الأدوية والسلامة",
            summary = "ملخص توعوي حول دواء الميتفورمين وتنبيهاته العامة وفق صفحة الهيئة بتاريخ 2025-03-27.",
            body = "الميتفورمين من الأدوية الشائعة المستخدمة لعلاج السكري من النوع الثاني وفق وصفة الطبيب.\n\n" +
                "نقاط سلامة عامة:\n" +
                "• يُستخدم فقط حسب الجرعة والطريقة الموصوفة من الطبيب (ولا يُنصح بتعديله أو إيقافه ذاتيًا).\n" +
                "• أبلغ طبيبك قبل أي فحص يتطلب صبغة إشعاعية، أو عند الإصابة بجفاف شديد أو قيء مستمر أو مشاكل في الكلى.\n" +
                "• لأحدث التفاصيل والتحذيرات والتفاعلات الدوائية، راجع النشرة الداخلية المعتمدة أو صفحة الدواء في الهيئة العامة للغذاء والدواء.\n" +
                "• تاريخ صفحة المصدر المرجعي: 2025-03-27 (قابلة للتحديث عند الاتصال).",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — الميتفورمين",
            sourceUrl = "https://www.sfda.gov.sa/ar/drugs-list",
            lastReviewed = "2026-12-26",
            sourceDate = "2025-03-27",
            version = "1.0",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.UPDATABLE,
            questionAr = "ما أبرز معلومات السلامة حول الميتفورمين؟",
            keywords = listOf("ميتفورمين", "metformin", "جلوكوفاج", "منظم السكر", "دواء", "كلية", "كلى", "صبغة"),
        ),
        HealthArticle(
            id = "sfda_sglt2_historical",
            recordId = "SFDA-DRUG-002",
            title = "مثبطات SGLT2 — مادة سلامة تاريخية (2022-06-20)",
            category = "الأدوية والسلامة",
            summary = "تنبيه سلامة تاريخي من الهيئة حول الحماض الكيتوني والالتزام بتوجيه الطبيب؛ يُنصح بمراجعة أحدث نشرة.",
            body = "حالة المادة: **مادة سلامة تاريخية (2022-06-20) — يُنصح بمراجعة أحدث نشرة دوائية معتمدة وعدم التعامل معها كتحديث راهن منفرد.**\n\n" +
                "تشمل فئة مثبطات الناقل المشترك للصوديوم والجلوكوز 2 (SGLT2) أدوية تُستخدم في علاج السكري من النوع الثاني وحالات أخرى يحددها الطبيب.\n\n" +
                "نقاط سلامة عامة موثقة:\n" +
                "• من المخاطر التي نُبِّه إليها تاريخيًا: احتمالية نادرة لحدوث حماض كيتوني سكري حتى مع قراءات سكر ليست شديدة الارتفاع، خصوصًا أثناء المرض الشديد أو الجفاف أو قبل العمليات الجراحية.\n" +
                "• راجع طبيبك فورًا عند الغثيان أو القيء أو ألم البطن أو الإرهاق الشديد أو صعوبة التنفس.\n" +
                "• لا توقف الدواء من تلقاء نفسك دون استشارة الطبيب.",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — سلامة مثبطات SGLT2",
            sourceUrl = "https://www.sfda.gov.sa/ar/warnings",
            lastReviewed = "2026-12-26",
            sourceDate = "2022-06-20",
            version = "1.0-hist",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.HISTORICAL,
            connectivityTier = ConnectivityTier.UPDATABLE,
            questionAr = "ما تحذيرات السلامة التاريخية لمثبطات SGLT2؟",
            keywords = listOf("sglt2", "جارديانس", "فورسيجا", "امباجليفلوزين", "داباجليفلوزين", "كيتون", "تاريخية", "2022"),
        ),
        HealthArticle(
            id = "sfda_awiqli_insulin_pens",
            recordId = "SFDA-INS-001",
            title = "إنسولين أويكلي (Awiqli) وسلامة أقلام الإنسولين",
            category = "الأدوية والسلامة",
            summary = "ملخص حول إنسولين Icodec الأسبوعي (أويكلي) وقاعدة استخدام قلم الإنسولين لمستخدم واحد فقط.",
            body = "• **إنسولين أويكلي (Awiqli / Insulin Icodec)**: مستحضر إنسولين قاعدي طويل المفعول يُعطى مرة أسبوعيًا حسب تقييم ووصفة الطبيب المختص فقط. لا يجوز التبديل بينه وبين أي إنسولين يومي إلا بخطة طبية دقيقة.\n\n" +
                "• **قاعدة سلامة أقلام الإنسولين (SFDA)**: قلم الإنسولين مخصّص **لمستخدم واحد فقط**. يُمنع مشاركة القلم أو الخرطوشة بين شخصين حتى مع تغيير الإبرة، لتفادي انتقال العدوى المنقولة بالدم.\n\n" +
                "• احرص دائمًا على التحقق من شروط التخزين وتاريخ الفتح المدون في النشرة المعتمدة للدواء.",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — سلامة الإنسولين",
            sourceUrl = "https://www.sfda.gov.sa/ar/drugs-list",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.0",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "ما هو إنسولين أويكلي وما قواعد استخدام أقلام الإنسولين؟",
            keywords = listOf("أويكلي", "اويكلي", "awiqli", "icodec", "اسبوعي", "أسبوعي", "قلم انسولين", "قلم إنسولين", "أقلام", "اقلام", "مشاركة", "ابرة", "إبرة"),
        ),
        HealthArticle(
            id = "sfda_vigilance_nutrition_calc",
            recordId = "SFDA-VIG-001",
            title = "نظام تيقظ ودليل البطاقة التغذوية (2026-02-26)",
            category = "التغذية والصيام",
            summary = "كيفية الإبلاغ عن الأعراض الجانبية عبر تيقظ، والاستفادة من دليل البطاقة التغذوية والحاسبة الذكية.",
            body = "• **نظام تيقظ (المركز الوطني للتيقظ - SFDA)**: يمكنك الإبلاغ عن أي آثار جانبية أو مشكلات جودة محتملة للأدوية أو الأجهزة الطبية عبر القنوات الرسمية للهيئة (الهاتف الموحد 19999 أو بوابة تيقظ عند الاتصال).\n\n" +
                "• **دليل البطاقة التغذوية والحاسبة الذكية (بتاريخ 2026-02-26)**: أداة توعوية رسمية من الهيئة تساعد المستهلك على قراءة القيم الغذائية على المنتجات المعلّبة (مثل السكريات المضافة، الكربوهيدرات، الصوديوم، والدهون المشبعة) لمقارنة الخيارات اليومية بوعي.",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — تيقظ والبطاقة التغذوية",
            sourceUrl = "https://www.sfda.gov.sa/ar/nutritional-label",
            lastReviewed = "2026-12-26",
            sourceDate = "2026-02-26",
            version = "1.0",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.UPDATABLE,
            questionAr = "كيف أبلغ عن عرض جانبي أو أقرأ البطاقة التغذوية؟",
            keywords = listOf("تيقظ", "بلاغ", "إبلاغ", "عرض جانبي", "19999", "بطاقة تغذوية", "البطاقة التغذوية", "حاسبة", "سعرات", "ملصق غذائي"),
        ),

        // ==================== 8. SFDA — إنذار FreeStyle Libre 3 ====================
        HealthArticle(
            id = "sfda_libre3_alert_1594",
            recordId = "SFDA-DEV-1594",
            title = "إنذار جهاز طبي: FreeStyle Libre 3 app (SA-18-10-26-1594)",
            category = "الحساسات والأجهزة",
            summary = "سجل مرجعي لإنذار مدرج في التقرير الأسبوعي WU2645 دون تفاصيل السبب أو الإصدارات المتأثرة — يحتاج مراجعة.",
            body = "بيانات الإنذار كما وردت في التقرير الأسبوعي للهيئة العامة للغذاء والدواء:\n" +
                "• رقم الإنذار: SA-18-10-26-1594\n" +
                "• رقم التقرير الأسبوعي: WU2645\n" +
                "• تاريخ نشر التقرير: 1 نوفمبر 2026 (للفترة 25–31 أكتوبر 2026)\n" +
                "• اسم المنتج: FreeStyle Libre 3 app\n" +
                "• الشركة المصنّعة: Abbott Laboratories Inc.\n" +
                "• الممثل المعتمد: Mediserv\n\n" +
                "تنبيه دقة وأمانة مهمة:\n" +
                "• **تفاصيل سبب الإنذار والإصدارات المتأثرة غير متوفرة في هذا الملخص المحلي.**\n" +
                "• لا يُفهم من هذا السجل أن جميع مستخدمي Libre 3 أو جميع الحساسات متأثرون.\n" +
                "• يُنصح بالتحقق من التفاصيل الرسمية الكاملة لدى الهيئة (SFDA) أو الممثل المعتمد أو شركة Abbott عند الاتصال، مع الاستمرار في التحقق بجهاز القياس المنزلي إذا ظهرت أعراض لا تتطابق مع قراءة الحساس.",
            sourceName = "الهيئة العامة للغذاء والدواء السعودية (SFDA) — التقرير الأسبوعي WU2645",
            sourceUrl = LIBRE3_ALERT_URL,
            lastReviewed = "2026-12-26",
            sourceDate = "2026-11-01",
            version = "1.0",
            repository = KnowledgeRepository.SFDA,
            verificationStatus = VerificationStatus.NEEDS_REVIEW,
            connectivityTier = ConnectivityTier.REQUIRES_CONNECTION,
            questionAr = "هل يوجد إنذار أو تحذير رسمي حول تطبيق FreeStyle Libre 3؟",
            keywords = listOf("libre", "libre 3", "ليبر", "ليبر 3", "حساس", "انذار", "إنذار", "تحذير", "استدعاء", "1594", "sa-18-10-26-1594", "wu2645", "mediserv", "abbott"),
        ),

        // ==================== 9. التحليلات والمفاهيم ====================
        HealthArticle(
            id = "lib_tir_gmi",
            recordId = "MOH-ANL-001",
            title = "معنى TIR وTAR وTBR وGMI ومؤشر التباين CV",
            category = "التحليلات والمفاهيم",
            summary = "شرح مبسط لأهم مؤشرات تقارير مراقبة الجلوكوز المستمرة.",
            body = "• الوقت داخل النطاق (TIR): نسبة القراءات بين 70 و180 ملغ/ديسيلتر (الهدف العام لكثير من البالغين ≥70% ما لم يحدد الطبيب هدفًا مختلفًا).\n" +
                "• الوقت أعلى النطاق (TAR): نسبة القراءات فوق 180.\n" +
                "• الوقت أقل النطاق (TBR): نسبة القراءات أقل من 70 (الهدف العام <4%).\n" +
                "• مؤشر إدارة الجلوكوز (GMI): تقدير حسابي من متوسط القراءات (يتطلب ≥14 يومًا) ولا يغني عن فحص HbA1c المخبري.\n" +
                "• معامل التباين (CV): يقيس مدى تذبذب السكر؛ يُعد ≤36% مؤشرًا عامًا على استقرار أفضل.",
            sourceName = "دليل تقارير السكري والجمعية السعودية للسكري والغدد الصماء",
            sourceUrl = "https://www.moh.gov.sa",
            lastReviewed = "2026-12-26",
            sourceDate = "2026",
            version = "1.2",
            repository = KnowledgeRepository.VERIFIED_QA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "وش يعني TIR وGMI وCV في التقارير؟",
            keywords = listOf("tir", "tar", "tbr", "gmi", "cv", "نطاق", "وقت", "مؤشر", "تباين", "تراكمي", "hba1c", "تحليل", "تقرير"),
        ),
        HealthArticle(
            id = "lib_abbott_integration",
            recordId = "SUK-DEV-002",
            title = "حالة التكامل مع حساس FreeStyle Libre 3",
            category = "الحساسات والأجهزة",
            summary = "توضيح شفاف حول حدود التكامل الحالي وأهمية الاعتماد على التطبيق الرسمي.",
            body = "يعمل تطبيق سُكّري بوضع شفاف ومستقل دون استخدام طرق غير رسمية أو قراءات وهمية:\n" +
                "• لا يُفعّل البث المباشر من حساس FreeStyle Libre 3 إلا بعد توفر تكامل رسمي مصرح به من Abbott.\n" +
                "• يمكنك حاليًا فحص توافق الهاتف (Bluetooth LE وإعدادات البطارية والإشعارات)، تسجيل عمر الحساس، واستيراد ملفات CSV الرسمية محليًا.\n" +
                "• يُنصح بمراجعة إنذار SFDA رقم SA-18-10-26-1594 عند الاتصال للتحقق من تفاصيل الإصدارات إن كنت تستخدم تطبيق Libre 3.",
            sourceName = "وثيقة سلامة وشفافية سُكّري",
            sourceUrl = "https://www.sfda.gov.sa",
            lastReviewed = "2026-12-26",
            sourceDate = "2026-12-26",
            version = "1.2",
            repository = KnowledgeRepository.VERIFIED_QA,
            verificationStatus = VerificationStatus.VERIFIED,
            connectivityTier = ConnectivityTier.OFFLINE_CORE,
            questionAr = "هل يدعم التطبيق الربط المباشر مع حساس Libre 3 الآن؟",
            keywords = listOf("ربط", "تكامل", "مباشر", "بلوتوث", "libre3", "abbott", "مستشعر", "infinix"),
        ),
    )
}
