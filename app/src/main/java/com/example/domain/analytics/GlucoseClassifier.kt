package com.example.domain.analytics

import androidx.compose.ui.graphics.Color
import com.example.data.db.GlucoseReadingEntity
import com.example.data.model.ReadingPeriod
import com.example.data.prefs.UserSettings

enum class GlucoseStatusCategory(val labelAr: String, val badgeAr: String?) {
    URGENT_LOW("الجلوكوز منخفض جدًا", "تنبيه انخفاض حرج"),
    LOW("الجلوكوز منخفض", "تنبيه انخفاض"),
    IN_RANGE("الجلوكوز في النطاق", null),
    HIGH("الجلوكوز مرتفع", null),
    URGENT_HIGH("الجلوكوز مرتفع جدًا", null),
    UNCERTAIN("قراءة مسجلة (حدد التوقيت والهدف)", null),
}

data class GlucoseClassification(
    val category: GlucoseStatusCategory,
    val labelAr: String,
    val badgeAr: String?,
    val appliedRangeLabel: String,
    val safetyGuidance: String?,
    val lightAccent: Color,
    val lightBgStart: Color,
    val lightBgEnd: Color,
    val lightNumber: Color,
    val lightBorder: Color,
    val darkAccent: Color,
    val darkBgStart: Color,
    val darkBgEnd: Color,
    val darkNumber: Color,
    val darkBorder: Color,
) {
    fun accent(isDark: Boolean): Color = if (isDark) darkAccent else lightAccent
    fun bgStart(isDark: Boolean): Color = if (isDark) darkBgStart else lightBgStart
    fun bgEnd(isDark: Boolean): Color = if (isDark) darkBgEnd else lightBgEnd
    fun number(isDark: Boolean): Color = if (isDark) darkNumber else lightNumber
    fun border(isDark: Boolean): Color = if (isDark) darkBorder else lightBorder
}

/**
 * Centralized, period-aware glucose classification based on Saudi MOH adult daily monitoring targets:
 * - Before meals / fasting: 80–130 mg/dL (customizable)
 * - 1–2 hours after meals: < 180 mg/dL (customizable)
 * - Hypoglycemia safety threshold: < 70 mg/dL (independent safety state)
 * - Note: strictly for daily monitoring — NEVER used to diagnose diabetes from a single reading.
 */
object GlucoseClassifier {
    fun isPreMealPeriod(period: ReadingPeriod?): Boolean = when (period) {
        ReadingPeriod.FASTING,
        ReadingPeriod.BEFORE_BREAKFAST,
        ReadingPeriod.BEFORE_LUNCH,
        ReadingPeriod.BEFORE_DINNER -> true
        else -> false
    }

    fun isPostMealPeriod(period: ReadingPeriod?): Boolean = when (period) {
        ReadingPeriod.POST_MEAL,
        ReadingPeriod.AFTER_BREAKFAST,
        ReadingPeriod.AFTER_LUNCH,
        ReadingPeriod.AFTER_DINNER -> true
        else -> false
    }

    fun targetBoundsForPeriod(
        period: ReadingPeriod?,
        settings: UserSettings,
    ): Pair<Double, Double> {
        return when {
            isPreMealPeriod(period) -> settings.preMealTargetLowMgDl to settings.preMealTargetHighMgDl
            isPostMealPeriod(period) -> settings.lowThresholdMgDl to settings.postMealTargetHighMgDl
            else -> settings.targetLowMgDl to settings.targetHighMgDl
        }
    }

    fun classifyReading(
        reading: GlucoseReadingEntity,
        settings: UserSettings,
    ): GlucoseClassification {
        val period = runCatching { ReadingPeriod.valueOf(reading.period) }.getOrNull()
        val hasValidContext = reading.measuredAtMillis > 0L &&
            period != null &&
            settings.targetLowMgDl > 0.0 &&
            settings.targetHighMgDl > settings.targetLowMgDl
        if (!hasValidContext) {
            return uncertainClassification()
        }
        return classifyValue(reading.valueMgDl, period, settings)
    }

    fun classifyValue(
        mgDl: Double,
        period: ReadingPeriod?,
        settings: UserSettings,
    ): GlucoseClassification {
        val lowSafe = settings.lowThresholdMgDl
        val urgentLow = settings.urgentLowMgDl
        val urgentHigh = settings.urgentHighMgDl
        val ketoneCaution = if (mgDl >= 240.0) {
            " تنبيه سلامة: عند ارتفاع السكر إلى 240 ملغ/دل أو أكثر يُنصح بفحص الكيتونات والتأكد من الأعراض حسب خطة طبيبك."
        } else {
            ""
        }

        // BEFORE_SLEEP: Do NOT invent a generic medical target when user has no doctor-defined bedtime target
        if (period == ReadingPeriod.BEFORE_SLEEP && !settings.hasCustomBedtimeTarget()) {
            val safetyCategory = when {
                mgDl < urgentLow -> GlucoseStatusCategory.URGENT_LOW
                mgDl < lowSafe -> GlucoseStatusCategory.LOW
                mgDl > urgentHigh -> GlucoseStatusCategory.URGENT_HIGH
                else -> null
            }
            if (safetyCategory == null) {
                return GlucoseClassification(
                    category = GlucoseStatusCategory.UNCERTAIN,
                    labelAr = "قراءة قبل النوم",
                    badgeAr = if (mgDl >= 240.0) "فحص الكيتونات" else null,
                    appliedRangeLabel = "لم يُحدد هدف خاص قبل النوم — يُرجى تحديده مع طبيبك",
                    safetyGuidance = if (mgDl >= 240.0) ketoneCaution.trim() else null,
                    lightAccent = Color(0xFF3E6058),
                    lightBgStart = Color(0xFFE7F0EC),
                    lightBgEnd = Color(0xFFF6FAF8),
                    lightNumber = Color(0xFF1E3A33),
                    lightBorder = Color(0xFFC8DBD3),
                    darkAccent = Color(0xFF9AC2B6),
                    darkBgStart = Color(0xFF1C352E),
                    darkBgEnd = Color(0xFF142722),
                    darkNumber = Color(0xFFE2F1EC),
                    darkBorder = Color(0xFF31564B),
                )
            }
        }

        val (targetLow, targetHigh) = if (period == ReadingPeriod.BEFORE_SLEEP && settings.hasCustomBedtimeTarget()) {
            settings.bedtimeTargetLowMgDl to settings.bedtimeTargetHighMgDl
        } else {
            targetBoundsForPeriod(period, settings)
        }

        val timingNote = when {
            period == ReadingPeriod.BEFORE_SLEEP && settings.hasCustomBedtimeTarget() ->
                "هدف قبل النوم المخصّص: ${settings.unit.format(targetLow)}–${settings.unit.format(targetHigh)} ${settings.unit.code}"
            isPreMealPeriod(period) -> "هدف قبل الوجبات/صائم: ${settings.unit.format(targetLow)}–${settings.unit.format(targetHigh)} ${settings.unit.code}"
            isPostMealPeriod(period) -> "هدف بعد الوجبة: أقل من ${settings.unit.format(targetHigh)} ${settings.unit.code}"
            else -> "النطاق المستهدف: ${settings.unit.format(targetLow)}–${settings.unit.format(targetHigh)} ${settings.unit.code}"
        }

        val category = when {
            mgDl < urgentLow -> GlucoseStatusCategory.URGENT_LOW
            mgDl < lowSafe -> GlucoseStatusCategory.LOW
            mgDl > urgentHigh -> GlucoseStatusCategory.URGENT_HIGH
            mgDl > targetHigh -> GlucoseStatusCategory.HIGH
            else -> GlucoseStatusCategory.IN_RANGE
        }

        return when (category) {
            GlucoseStatusCategory.URGENT_LOW -> GlucoseClassification(
                category = category,
                labelAr = category.labelAr,
                badgeAr = category.badgeAr,
                appliedRangeLabel = timingNote,
                safetyGuidance = "هبوط حرج (< ${settings.unit.format(urgentLow)} ${settings.unit.code}). التزم فوراً بخطة الطبيب للهبوط، واطلب الإسعاف 997 عند فقدان الوعي أو عدم التحسن.",
                lightAccent = Color(0xFF9B1C24),
                lightBgStart = Color(0xFFFADADA),
                lightBgEnd = Color(0xFFFEEEEE),
                lightNumber = Color(0xFF7D1119),
                lightBorder = Color(0xFFE5484D),
                darkAccent = Color(0xFFFF8A8A),
                darkBgStart = Color(0xFF44181D),
                darkBgEnd = Color(0xFF2D1215),
                darkNumber = Color(0xFFFFB3B3),
                darkBorder = Color(0xFFE5484D),
            )
            GlucoseStatusCategory.LOW -> GlucoseClassification(
                category = category,
                labelAr = category.labelAr,
                badgeAr = category.badgeAr,
                appliedRangeLabel = timingNote,
                safetyGuidance = "قراءة أقل من ${settings.unit.format(lowSafe)} ${settings.unit.code}. تحقق من الأعراض وتصرّف وفق خطة الطبيب المعتمدة لانخفاض السكر.",
                lightAccent = Color(0xFFB3262E),
                lightBgStart = Color(0xFFFCE2E2),
                lightBgEnd = Color(0xFFFFF1F1),
                lightNumber = Color(0xFF8C1920),
                lightBorder = Color(0xFFE5484D),
                darkAccent = Color(0xFFF58E8E),
                darkBgStart = Color(0xFF421C20),
                darkBgEnd = Color(0xFF2B1417),
                darkNumber = Color(0xFFFFC1C1),
                darkBorder = Color(0xFF8A393E),
            )
            GlucoseStatusCategory.URGENT_HIGH -> GlucoseClassification(
                category = category,
                labelAr = category.labelAr,
                badgeAr = if (mgDl >= 240.0) "فحص الكيتونات" else null,
                appliedRangeLabel = timingNote,
                safetyGuidance = ("ارتفاع شديد (> ${settings.unit.format(urgentHigh)} ${settings.unit.code}). لا تشخّص الحماض الكيتوني من الرقم وحده؛ راجع الأعراض وخطة طبيبك أو تواصل مع 937." + ketoneCaution).trim(),
                lightAccent = Color(0xFFB32B20),
                lightBgStart = Color(0xFFFDE0DC),
                lightBgEnd = Color(0xFFFFF1EF),
                lightNumber = Color(0xFF8A1D14),
                lightBorder = Color(0xFFE5484D),
                darkAccent = Color(0xFFF4897B),
                darkBgStart = Color(0xFF421C19),
                darkBgEnd = Color(0xFF2B1311),
                darkNumber = Color(0xFFFFC0B7),
                darkBorder = Color(0xFF873930),
            )
            GlucoseStatusCategory.HIGH -> GlucoseClassification(
                category = category,
                labelAr = category.labelAr,
                badgeAr = if (mgDl >= 240.0) "فحص الكيتونات" else null,
                appliedRangeLabel = timingNote,
                safetyGuidance = ("أعلى من الهدف المحدد لهذا التوقيت. لا تعدّل جرعة الدواء بنفسك ووثّق أي وجبة أو ملاحظة قريبة." + ketoneCaution).trim(),
                lightAccent = Color(0xFF9C6300),
                lightBgStart = Color(0xFFFFF1C7),
                lightBgEnd = Color(0xFFFFF9E6),
                lightNumber = Color(0xFF7A4B00),
                lightBorder = Color(0xFFF2C94C),
                darkAccent = Color(0xFFF6C667),
                darkBgStart = Color(0xFF3E3012),
                darkBgEnd = Color(0xFF2A210D),
                darkNumber = Color(0xFFFCE0A2),
                darkBorder = Color(0xFF7D6122),
            )
            GlucoseStatusCategory.IN_RANGE -> GlucoseClassification(
                category = category,
                labelAr = category.labelAr,
                badgeAr = null,
                appliedRangeLabel = timingNote,
                safetyGuidance = null,
                lightAccent = Color(0xFF17704A),
                lightBgStart = Color(0xFFDDF0E4),
                lightBgEnd = Color(0xFFEFF8F2),
                lightNumber = Color(0xFF153F35),
                lightBorder = Color(0xFF22A06B),
                darkAccent = Color(0xFF66D19E),
                darkBgStart = Color(0xFF15382B),
                darkBgEnd = Color(0xFF102820),
                darkNumber = Color(0xFFC8F3DC),
                darkBorder = Color(0xFF2E6E52),
            )
            GlucoseStatusCategory.UNCERTAIN -> uncertainClassification()
        }
    }

    private fun uncertainClassification() = GlucoseClassification(
        category = GlucoseStatusCategory.UNCERTAIN,
        labelAr = GlucoseStatusCategory.UNCERTAIN.labelAr,
        badgeAr = null,
        appliedRangeLabel = "يلزم تحديد توقيت القياس وأهداف صالحة",
        safetyGuidance = null,
        lightAccent = Color(0xFF566E64),
        lightBgStart = Color(0xFFE8F0EC),
        lightBgEnd = Color(0xFFFCFBF7),
        lightNumber = Color(0xFF253B32),
        lightBorder = Color(0xFFDDD7C7),
        darkAccent = Color(0xFF9EB5AA),
        darkBgStart = Color(0xFF1F3830),
        darkBgEnd = Color(0xFF162A24),
        darkNumber = Color(0xFFF1F0EA),
        darkBorder = Color(0xFF2C4D42),
    )

    fun dotColorForValue(
        mgDl: Double,
        period: ReadingPeriod?,
        settings: UserSettings,
    ): Color {
        val (_, targetHigh) = targetBoundsForPeriod(period, settings)
        return when {
            mgDl < settings.urgentLowMgDl -> Color(0xFFC62828)
            mgDl < settings.lowThresholdMgDl -> Color(0xFFE5484D)
            mgDl > settings.urgentHighMgDl -> Color(0xFFE5484D)
            mgDl > targetHigh -> Color(0xFFE6B422)
            else -> Color(0xFF22A06B)
        }
    }
}
