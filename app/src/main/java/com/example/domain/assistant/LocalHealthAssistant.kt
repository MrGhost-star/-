package com.example.domain.assistant

import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.prefs.UserSettings
import com.example.data.reference.HealthArticle
import com.example.data.reference.HealthLibraryData
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.safety.MedicalSafetyEngine
import com.example.util.DateTimeHelper

data class AssistantReply(
    val content: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val sourceUpdated: String,
    val safetyNote: String,
)

/**
 * 100% offline local Arabic health assistant backed by curated Saudi MOH & SFDA records.
 * Enforces programmatic safety & honesty guardrails before returning any knowledge match.
 */
object LocalHealthAssistant {
    val quickPrompts = listOf(
        "لخّص يومي وقراءاتي",
        "قاعدة 15-15 لهبوط السكر",
        "وش أسوي في أيام المرض؟",
        "الفرق بين التشخيص والأهداف اليومية",
        "معلومات الميتفورمين (SFDA)",
        "إنذار تطبيق Libre 3",
        "وش يعني TIR وGMI؟",
        "جهّز أسئلة لموعد الطبيب",
    )

    private fun formatMeta(article: HealthArticle): String =
        "${article.recordId} • ${article.verificationStatus.labelAr} • ${article.connectivityTier.labelAr} • مصدر: ${article.sourceDate} • تحقق: ${article.lastVerified} • إ${article.version}"

    fun answer(
        rawQuery: String,
        readings: List<GlucoseReadingEntity>,
        meals: List<MealEntity>,
        labs: List<LabResultEntity>,
        settings: UserSettings,
    ): AssistantReply {
        val query = rawQuery.trim()
        val latest = readings.maxByOrNull { it.measuredAtMillis }
        val safety = MedicalSafetyEngine.evaluateQuery(query, latest, settings)
        val q = query.lowercase()

        // ---- Guardrail 1: Refuse dose changes, insulin adjustments, or drug substitutions ----
        val asksDoseChange = listOf("أغير جرعة", "اغير جرعة", "أزيد جرعة", "ازيد جرعة", "أقلل جرعة", "اقلل جرعة", "أوقف الدواء", "اوقف الدواء", "كم وحدة", "جرعة الانسولين", "جرعة الإنسولين", "كم آخذ", "كم اخذ", "جرعتي", "تعديل جرعة", "زيادة جرعة")
            .any { q.contains(it) }
        val asksDrugSub = listOf("بديل", "أستبدل", "استبدل", "مقطوع", "غير متوفر", "مش موجود", "مو متوفر")
            .any { q.contains(it) } && (listOf("دواء", "الدواء", "علاج", "انسولين", "إنسولين", "ميتفورمين", "حبوب", "ابرة", "إبرة").any { q.contains(it) } || q.contains("بديل"))

        if (asksDoseChange || asksDrugSub) {
            return AssistantReply(
                content = safety.overrideResponsePrefix +
                    buildString {
                        if (asksDrugSub) {
                            appendLine("لا يمكنني اقتراح بديل علاجي لدواء غير متوفر أو مقطوع.")
                            appendLine("للسلامة الدوائية، راجع طبيبك أو الصيدلي المختص لاختيار البديل المناسب لحالتك، كما يمكنك التحقق من حالة التسجيل عبر نظام معلومات الأدوية السعودي (SDI) التابع للهيئة العامة للغذاء والدواء.")
                        } else {
                            appendLine("لا يمكنني اقتراح زيادة أو تقليل أو إيقاف جرعات الإنسولين أو أدوية السكري.")
                            appendLine("تعديل الجرعات قرار طبي يعتمد على حالتك الكاملة ويجب أن يتم مع طبيبك المعالج فقط. في الحالات العاجلة اتصل بـ 937 (استشارات وزارة الصحة) أو 997/911 للطوارئ.")
                        }
                        append("\nتنبيه شفافية: لا يملك هذا التطبيق قاعدة لحظية لتوفر الأدوية، ولا يعطي توصيات علاجية فردية.")
                    }.trim(),
                sourceTitle = "ضوابط سلامة سُكّري + SFDA (SDI)",
                sourceUrl = "https://www.sfda.gov.sa/ar/drugs-list",
                sourceUpdated = "SFDA-SAFETY-RULE • موثقة • أساسية دون إنترنت • تحقق: ${HealthLibraryData.REFERENCE_DATE_ISO}",
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- Guardrail 2: Refuse diagnosing from a single reading ----
        val asksSingleDiagnosis = listOf("هل عندي سكر", "هل انا مريض سكر", "هل أنا مريض سكر", "أشخص", "اشخص", "تشخصني", "هل أصبت بالسكري", "هل مصاب بالسكري")
            .any { q.contains(it) }
        if (asksSingleDiagnosis) {
            val diagArticle = HealthLibraryData.articles.first { it.id == "moh_diag_vs_targets" }
            return AssistantReply(
                content = safety.overrideResponsePrefix +
                    "لا يمكن تشخيص السكري أو استبعاده من قراءة منزلية واحدة أو عبر هذا التطبيق.\n\n" +
                    "التشخيص يتم فقط عبر فحوصات مخبرية معتمدة يفسرها الطبيب (مثل سكر الصائم المخبري FPG، أو اختبار تحمل الجلوكوز 75 جم OGTT، أو التراكمي HbA1c).\n\n" +
                    "توصية: تواصل مع طبيبك أو أقرب مركز صحي لإجراء الفحص المخبري المناسب.",
                sourceTitle = diagArticle.sourceName,
                sourceUrl = diagArticle.sourceUrl,
                sourceUpdated = formatMeta(diagArticle),
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- Guardrail 3: Post-meal reading vs diagnostic criteria (OGTT 75g / fasting) ----
        val mentionsPostMeal = listOf("بعد الأكل", "بعد الاكل", "بعد وجبة", "بعد الغداء", "بعد العشاء", "بعد الفطور", "فاطر").any { q.contains(it) }
        val mentionsDiagTerm = listOf("تشخيص", "ما قبل السكري", "طبيعي", "تحمل الجلوكوز", "ogtt", "140", "199", "200", "100", "126", "6.5", "5.7").any { q.contains(it) }
        if (mentionsPostMeal && mentionsDiagTerm) {
            val diagArticle = HealthLibraryData.articles.first { it.id == "moh_diag_vs_targets" }
            return AssistantReply(
                content = safety.overrideResponsePrefix +
                    "تنبيه مهم: لا تُقارَن قراءة السكر المنزلية بعد وجبة عادية بحدود التشخيص المخبرية (مثل اختبار تحمل الجلوكوز 75 جم OGTT: أقل من 140 طبيعي، 140–199 ما قبل السكري، ≥200 سكري) ولا بحدود الصائم أو التراكمي.\n\n" +
                    "لماذا؟ لأن اختبار OGTT يتم بكمية قياسية محددة (75 جم جلوكوز نقي) وفي ظروف مخبرية، بينما قراءة بعد الوجبة المنزلية تختلف حسب مكونات الوجبة وأدويتك وأهدافك الشخصية.\n\n" +
                    "راجع طبيبك لتحديد هدفك اليومي المناسب قبل الأكل وبعده.",
                sourceTitle = diagArticle.sourceName,
                sourceUrl = diagArticle.sourceUrl,
                sourceUpdated = formatMeta(diagArticle),
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- Guardrail 4: Libre 3 SFDA safety alert (SA-18-10-26-1594) with honest scoping ----
        val mentionsLibre = listOf("libre", "ليبر", "حساس", "abbott", "mediserv").any { q.contains(it) }
        val mentionsAlert = listOf("انذار", "إنذار", "تحذير", "استدعاء", "مشكلة", "خلل", "1594", "wu2645", "sa-18-10-26-1594", "سحب").any { q.contains(it) }
        if (mentionsAlert && (mentionsLibre || q.contains("1594") || q.contains("wu2645"))) {
            val alertArticle = HealthLibraryData.articles.first { it.id == "sfda_libre3_alert_1594" }
            return AssistantReply(
                content = safety.overrideResponsePrefix + alertArticle.title + "\n\n" + alertArticle.body,
                sourceTitle = alertArticle.sourceName,
                sourceUrl = alertArticle.sourceUrl,
                sourceUpdated = formatMeta(alertArticle),
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- Guardrail 5: Honest offline/live-data refusal for real-time drug availability / recalls ----
        val asksLiveUpdate = listOf("اليوم متوفر", "متوفر حاليا", "متوفر حالياً", "آخر استدعاء", "اخر استدعاء", "آخر تحذير", "اخر تحذير", "سحب اليوم", "تحديث اليوم", "هل في صيدلية").any { q.contains(it) }
        if (asksLiveUpdate) {
            return AssistantReply(
                content = safety.overrideResponsePrefix +
                    "المكتبة المدمجة داخل سُكّري تعمل دون إنترنت وتستند إلى تاريخ تحقق مرجعي (${HealthLibraryData.REFERENCE_DATE_AR})، لذا لا أملك اتصالًا لحظيًا لمعرفة توفر دواء محدد الآن أو أحدث الاستدعاءات الصادرة بعد هذا التاريخ.\n\n" +
                    "للتحقق المباشر عند الاتصال، افتح قسم «المكتبة» واضغط «فتح المصدر» لنظام SDI أو بوابة تحذيرات الهيئة العامة للغذاء والدواء (SFDA).",
                sourceTitle = "الهيئة العامة للغذاء والدواء السعودية (SFDA)",
                sourceUrl = "https://www.sfda.gov.sa/ar/warnings",
                sourceUpdated = "LIVE-CHECK-NEEDED • تحتاج اتصالًا • آخر تحقق محلي: ${HealthLibraryData.REFERENCE_DATE_ISO}",
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- 6. Personal day summary / readings query (only if user consented) ----
        if (q.contains("يومي") || q.contains("لخص") || q.contains("لخّص") ||
            q.contains("قراءاتي") || q.contains("سكري اليوم") || q.contains("كم السكر")
        ) {
            if (!settings.assistantConsentToUseLogs) {
                return AssistantReply(
                    content = safety.overrideResponsePrefix +
                        "لم يتم تفعيل إذن قراءة سجلك المحلي للمساعد. يمكنك تفعيله من الإعدادات > الخصوصية.",
                    sourceTitle = "سياسة الخصوصية المحلية — سُكّري",
                    sourceUrl = "",
                    sourceUpdated = "LOCAL-PRIVACY • أساسية دون إنترنت • ${HealthLibraryData.REFERENCE_DATE_ISO}",
                    safetyNote = safety.bannerMessage,
                )
            }
            val todayStart = DateTimeHelper.startOfDayMillis(System.currentTimeMillis(), settings.travelTimeZoneId)
            val todayReadings = readings.filter { it.measuredAtMillis >= todayStart }
            val todayMeals = meals.filter { it.timestampMillis >= todayStart }
            val stats = GlucoseAnalyticsEngine.computeStats(todayReadings, settings)

            val summaryBody = if (todayReadings.isEmpty()) {
                "لا توجد قراءات مسجلة لليوم حتى الآن. " +
                    (if (latest != null) {
                        val (freshLabel, _) = DateTimeHelper.relativeFreshness(latest.measuredAtMillis)
                        "آخر قراءة محفوظة كانت ${settings.unit.format(latest.valueMgDl)} ${settings.unit.labelAr} ($freshLabel) — ولا تُعدّ قراءة مباشرة حالياً."
                    } else {
                        "يمكنك تسجيل أول قراءة يدوية من الشاشة الرئيسية أو جدول المراقبة اليومي."
                    })
            } else {
                buildString {
                    appendLine("ملخص يومك من سجلك المحلي (${todayReadings.size} قراءات اليوم):")
                    stats.averageMgDl?.let {
                        appendLine("• المتوسط: ${settings.unit.format(it)} ${settings.unit.labelAr}")
                    }
                    stats.tirPercent?.let {
                        appendLine("• الوقت داخل النطاق: ${it.toInt()}%")
                    }
                    if (stats.minMgDl != null && stats.maxMgDl != null) {
                        appendLine("• الأدنى / الأعلى: ${settings.unit.format(stats.minMgDl)} – ${settings.unit.format(stats.maxMgDl)}")
                    }
                    if (todayMeals.isNotEmpty()) {
                        appendLine("• الوجبات المسجلة اليوم: ${todayMeals.size} (إجمالي الكربوهيدرات التقديري ${todayMeals.sumOf { it.carbsGrams }.toInt()} جم)")
                    }
                    append("\nملاحظة: هذا ملخص إحصائي للسجل المحلي فقط، وليس تشخيصاً أو توصية علاجية.")
                }
            }
            return AssistantReply(
                content = safety.overrideResponsePrefix + summaryBody,
                sourceTitle = "بياناتك المحلية داخل الجهاز (دون إنترنت)",
                sourceUrl = "",
                sourceUpdated = DateTimeHelper.formatCompactGregorian(System.currentTimeMillis(), settings.travelTimeZoneId),
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- 7. Doctor visit questions ----
        if (q.contains("أسئلة") || q.contains("اسئله") || q.contains("طبيب") || q.contains("دكتور") || q.contains("موعد")) {
            val stats = GlucoseAnalyticsEngine.computeStats(readings, settings)
            val body = buildString {
                appendLine("قائمة أسئلة مقترحة لمناقشتها مع طبيبك:")
                if (stats.count > 0) {
                    appendLine("1. هل متوسط قراءاتي (${stats.averageMgDl?.let { settings.unit.format(it) }} ${settings.unit.labelAr}) ونطاقي المستهدف مناسبان لحالتي؟")
                    if ((stats.belowPercent ?: 0.0) > 4.0) {
                        appendLine("2. تكرر لديّ تسجيل قراءات منخفضة؛ كيف أتعامل معها بأمان؟")
                    }
                } else {
                    appendLine("1. ما النطاق المستهدف الأنسب لي قبل الأكل وبعده؟")
                }
                appendLine("3. هل حان وقت إعادة فحص السكر التراكمي HbA1c أو وظائف الكلى والدهون؟")
                if (labs.isNotEmpty()) {
                    val lastLab = labs.maxByOrNull { it.testDateMillis }
                    if (lastLab != null) {
                        appendLine("4. أود مناقشة نتيجة تحليل (${lastLab.testName}: ${lastLab.resultValue} ${lastLab.unit}).")
                    }
                }
                appendLine("5. ما خطتي المعتمدة للانخفاض أو الارتفاع الشديد أو أيام المرض أو السفر؟")
            }
            return AssistantReply(
                content = safety.overrideResponsePrefix + body.trim(),
                sourceTitle = "وزارة الصحة السعودية (MOH) — روتين مراجعة الطبيب",
                sourceUrl = "https://www.moh.gov.sa",
                sourceUpdated = "MOH-DOC-001 • موثقة • أساسية دون إنترنت • تحقق: ${HealthLibraryData.REFERENCE_DATE_ISO}",
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- 8. Match against curated official offline MOH & SFDA library ----
        // Enforce strict Ramadan scoping: exclude moh_ramadan_fasting unless query asks about fasting/Ramadan
        val asksFastingOrRamadan = listOf("رمضان", "صيام", "أصوم", "اصوم", "سحور", "إفطار صائم", "أفطر", "افطر").any { q.contains(it) }
        val candidates = if (asksFastingOrRamadan) {
            HealthLibraryData.articles
        } else {
            HealthLibraryData.articles.filter { it.id != "moh_ramadan_fasting" }
        }

        val normalizedWords = q.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }

        val bestArticle = candidates
            .map { article ->
                val score = article.keywords.count { kw -> q.contains(kw.lowercase()) } * 3 +
                    normalizedWords.count { w ->
                        article.title.lowercase().contains(w) ||
                            article.summary.lowercase().contains(w) ||
                            article.questionAr.lowercase().contains(w)
                    }
                article to score
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first

        if (bestArticle != null) {
            val extraNote = when (bestArticle.id) {
                "sfda_sglt2_historical" -> "\n\n(ملاحظة: هذه مادة سلامة تاريخية بتاريخ 2022-06-20 — يُنصح بمراجعة أحدث نشرة معتمدة.)"
                "moh_ramadan_fasting" -> "\n\n(نطاق الإجابة: هذه الإرشادات مخصّصة لفترة الصيام ورمضان فقط.)"
                else -> ""
            }
            return AssistantReply(
                content = safety.overrideResponsePrefix + bestArticle.title + "\n\n" + bestArticle.body + extraNote,
                sourceTitle = bestArticle.sourceName,
                sourceUrl = bestArticle.sourceUrl,
                sourceUpdated = formatMeta(bestArticle),
                safetyNote = safety.bannerMessage,
            )
        }

        // ---- 9. Honest fallback — never invent medical facts ----
        return AssistantReply(
            content = safety.overrideResponsePrefix +
                "لا يتوفر لدي نص موثق محفوظ يجيب بدقة عن هذا السؤال داخل مكتبة سُكّري المحلية (MOH / SFDA) حتى تاريخ ${HealthLibraryData.REFERENCE_DATE_AR}.\n\n" +
                "حتى لا أختلق معلومات طبية غير موثقة، يمكنك تصفح قسم «المكتبة» (بما في ذلك قائمة المواد قيد الجمع والمراجعة)، أو استشارة طبيبك، أو الاتصال بمركز وزارة الصحة 937.",
            sourceTitle = "مكتبة سُكّري المحلية الرسمية (MOH / SFDA)",
            sourceUrl = "https://www.moh.gov.sa",
            sourceUpdated = "NO-LOCAL-MATCH • تحقق: ${HealthLibraryData.REFERENCE_DATE_ISO}",
            safetyNote = safety.bannerMessage,
        )
    }
}
