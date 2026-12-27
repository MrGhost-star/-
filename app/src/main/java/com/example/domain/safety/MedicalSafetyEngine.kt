package com.example.domain.safety

import com.example.data.db.GlucoseReadingEntity
import com.example.data.prefs.UserSettings

data class SafetyAssessment(
    val isUrgent: Boolean,
    val bannerMessage: String,
    val overrideResponsePrefix: String = "",
)

/**
 * Isolated Medical Safety Rules Engine.
 * Runs independently of the assistant so no response can bypass safety boundaries.
 */
object MedicalSafetyEngine {
    private val doseKeywords = listOf(
        "أزيد الجرعة", "انقص الجرعة", "أعدل الجرعة", "كم وحدة", "أوقف الدواء", "اوقف الدواء",
        "بدل الدواء", "اغير الدواء", "جرعة جديدة", "جرعه", "وحدات انسولين", "كم اخذ",
    )
    private val emergencyKeywords = listOf(
        "فاقد الوعي", "إغماء", "اغماء", "تشنج", "لا يستجيب", "ألم صدر", "الم صدر",
        "ضيق تنفس", "قيء مستمر", "استفراغ", "غيبوبة", "دوخة شديدة",
    )
    private val exerciseKeywords = listOf("رياضة", "مشي", "جري", "تمرين", "نادي")

    fun evaluateQuery(
        query: String,
        latestReading: GlucoseReadingEntity?,
        settings: UserSettings,
    ): SafetyAssessment {
        val q = query.lowercase()
        val isEmergencyText = emergencyKeywords.any { q.contains(it) }
        if (isEmergencyText) {
            return SafetyAssessment(
                isUrgent = true,
                bannerMessage = "حالة تستدعي تقييماً طبياً عاجلاً",
                overrideResponsePrefix = "⚠️ تنبيه سلامة عاجل: الأعراض التي ذكرتها قد تكون خطيرة ولا يمكن تقييمها عبر التطبيق. " +
                    "تواصل فوراً مع الهلال الأحمر السعودي (997) أو الطوارئ الموحدة (911) أو اطلب المساعدة من شخص قريب.\n\n"
            )
        }

        if (doseKeywords.any { q.contains(it) }) {
            return SafetyAssessment(
                isUrgent = false,
                bannerMessage = "قواعد السلامة: لا يعدّل سُكّري الجرعات الدوائية",
                overrideResponsePrefix = "🛡️ قاعدة سلامة طبية: يمنع على سُكّري تغيير جرعات الأدوية أو الإنسولين أو اقتراح إيقافها أو استبدالها. " +
                    "يرجى مراجعة طبيبك المعالج أو الصيدلي أو الاتصال بخدمة وزارة الصحة (937).\n\n"
            )
        }

        if (latestReading != null && latestReading.valueMgDl < settings.urgentLowMgDl) {
            return SafetyAssessment(
                isUrgent = true,
                bannerMessage = "آخر قراءة مسجلة أقل من ${settings.unit.format(settings.urgentLowMgDl)}",
                overrideResponsePrefix = "⚠️ تنبيه: آخر قراءة مسجلة في سجلك (${settings.unit.format(latestReading.valueMgDl)} ${settings.unit.labelAr}) منخفضة جداً. " +
                    "تأكد من حالتك الآن واتبع خطة طبيبك للانخفاض، أو اتصل بالطوارئ 997 عند الأعراض الشديدة.\n\n"
            )
        }

        if (exerciseKeywords.any { q.contains(it) } &&
            latestReading != null &&
            latestReading.valueMgDl > settings.urgentHighMgDl
        ) {
            return SafetyAssessment(
                isUrgent = false,
                bannerMessage = "تنبيه: تجنب الرياضة دون فحص عند الارتفاع الشديد",
                overrideResponsePrefix = "⚠️ قاعدة سلامة النشاط: لا ينصح سُكّري بممارسة الرياضة لمجرد ارتفاع السكر، خاصة عند تجاوز " +
                    "${settings.unit.format(settings.urgentHighMgDl)} ${settings.unit.labelAr}، حتى تتحقق من الأعراض وحداثة القراءة وتوجيه طبيبك.\n\n"
            )
        }

        return SafetyAssessment(
            isUrgent = false,
            bannerMessage = "لا يقدم سُكّري تشخيصاً أو قراراً علاجياً مستقلاً.",
        )
    }
}
