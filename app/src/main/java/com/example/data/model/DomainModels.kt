package com.example.data.model

enum class GlucoseUnit(val labelAr: String, val code: String) {
    MG_DL("ملغ/ديسيلتر", "mg/dL"),
    MMOL_L("مليمول/لتر", "mmol/L");

    fun format(mgDl: Double): String {
        return when (this) {
            MG_DL -> "${mgDl.toInt()}"
            MMOL_L -> String.format(java.util.Locale.US, "%.1f", mgDl / 18.0182)
        }
    }

    fun toMgDl(displayValue: Double): Double {
        return when (this) {
            MG_DL -> displayValue
            MMOL_L -> displayValue * 18.0182
        }
    }

    fun fromMgDl(mgDl: Double): Double {
        return when (this) {
            MG_DL -> mgDl
            MMOL_L -> mgDl / 18.0182
        }
    }
}

enum class GlucoseSource(val labelAr: String) {
    MANUAL("قراءة يدوية"),
    IMPORTED("مستوردة"),
    SENSOR_DIRECT("حساس مباشر"),
}

enum class ReadingPeriod(val labelAr: String) {
    FASTING("صائم"),
    POST_MEAL("فاطر"),
    RANDOM("عشوائي"),
    BEFORE_BREAKFAST("قبل الإفطار"),
    AFTER_BREAKFAST("بعد الإفطار بساعتين"),
    BEFORE_LUNCH("قبل الغداء"),
    AFTER_LUNCH("بعد الغداء بساعتين"),
    BEFORE_DINNER("قبل العشاء"),
    AFTER_DINNER("بعد العشاء بساعتين"),
    BEFORE_SLEEP("قبل النوم"),
}

enum class TrendDirection(val labelAr: String, val symbol: String) {
    FALLING_FAST("هبوط سريع", "↓↓"),
    FALLING("هبوط", "↓"),
    FALLING_SLOW("هبوط بطيء", "↘"),
    STABLE("مستقر", "→"),
    RISING_SLOW("ارتفاع بطيء", "↗"),
    RISING("ارتفاع", "↑"),
    RISING_FAST("ارتفاع سريع", "↑↑"),
    UNKNOWN("غير متاح", "•"),
}

enum class MealType(val labelAr: String) {
    BREAKFAST("إفطار"),
    LUNCH("غداء"),
    DINNER("عشاء"),
    SNACK("وجبة خفيفة"),
}

enum class ActivityType(val labelAr: String) {
    WALKING("المشي"),
    RUNNING("الجري"),
    CYCLING("ركوب الدراجة"),
    RESISTANCE("تمارين المقاومة"),
    STRETCHING("التمدد"),
    HOME_WORKOUT("رياضة منزلية"),
    DAILY("نشاط يومي"),
}

enum class ActivityIntensity(val labelAr: String) {
    LIGHT("خفيفة"),
    MODERATE("متوسطة"),
    HIGH("عالية"),
}

enum class SensorType(val displayName: String, val expectedDays: Int, val warmupMinutes: Int) {
    LIBRE_3("FreeStyle Libre 3", 14, 60),
    LIBRE_3_PLUS("FreeStyle Libre 3 Plus", 15, 60),
    OTHER("حساس مستقبلِي آخر", 14, 60),
}

enum class AlertRuleType(val labelAr: String, val isMedicalCritical: Boolean) {
    URGENT_LOW("انخفاض شديد", true),
    LOW("انخفاض السكر", true),
    HIGH("ارتفاع السكر", false),
    URGENT_HIGH("ارتفاع شديد", true),
    RAPID_CHANGE("تغير سريع بالسكر", false),
    SIGNAL_LOSS("فقدان الاتصال بالحساس", true),
    DATA_STALE("توقف استقبال القراءات", false),
    SENSOR_ERROR("مشكلة في الحساس", true),
    SENSOR_EXPIRING("قرب انتهاء الحساس", false),
    LOW_STOCK("انخفاض مخزون الدواء", false),
}

enum class AlertSeverity(val labelAr: String) {
    CRITICAL("حرج"),
    WARNING("تحذير"),
    INFO("معلومة"),
}

enum class DateDisplayMode(val labelAr: String) {
    BOTH("ميلادي وهجري"),
    GREGORIAN("ميلادي فقط"),
    HIJRI("هجري فقط"),
}

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("فاتح"),
    DARK("داكن"),
}

enum class ChartWindow(val labelAr: String, val millis: Long) {
    H3("3 ساعات", 3L * 3600_000L),
    H6("6 ساعات", 6L * 3600_000L),
    H12("12 ساعة", 12L * 3600_000L),
    H24("24 ساعة", 24L * 3600_000L),
    D7("7 أيام", 7L * 86_400_000L),
    D14("14 يوماً", 14L * 86_400_000L),
    D30("30 يوماً", 30L * 86_400_000L),
    D90("90 يوماً", 90L * 86_400_000L),
}

enum class AppTab(val labelAr: String) {
    HOME("الرئيسية"),
    MONITOR("الجلوكوز"),
    SCHEDULE("الجدول"),
    LOG("التغذية"),
    MEDICATIONS("الأدوية"),
    MORE("المزيد"),
}

enum class SubScreen {
    NONE,
    CONNECT_LIBRE3,
    GLUCOSE_SCHEDULE,
    ASSISTANT,
    LIBRARY,
    DEVICES,
    SAFETY,
    ALERTS,
    LABS,
    APPOINTMENTS,
    REMINDERS,
    REPORTS,
    SPECIAL_MODES,
    FAMILY_SHARING,
    SETTINGS,
    ABOUT,
}

enum class ScheduleSlot(
    val period: ReadingPeriod,
    val labelAr: String,
    val shortLabelAr: String,
    val defaultHour: Int,
    val defaultMinute: Int,
    val isPostMeal: Boolean,
    val linkedMealType: MealType?,
    val reminderTitleAr: String,
) {
    BEFORE_BREAKFAST(
        ReadingPeriod.BEFORE_BREAKFAST, "قبل الإفطار", "قبل إفطار",
        7, 0, false, MealType.BREAKFAST, "حان موعد قياس السكر قبل الإفطار",
    ),
    AFTER_BREAKFAST(
        ReadingPeriod.AFTER_BREAKFAST, "بعد الإفطار بساعتين", "بعد إفطار",
        9, 0, true, MealType.BREAKFAST, "حان موعد قياس السكر بعد الإفطار بساعتين",
    ),
    BEFORE_LUNCH(
        ReadingPeriod.BEFORE_LUNCH, "قبل الغداء", "قبل غداء",
        13, 0, false, MealType.LUNCH, "حان موعد قياس السكر قبل الغداء",
    ),
    AFTER_LUNCH(
        ReadingPeriod.AFTER_LUNCH, "بعد الغداء بساعتين", "بعد غداء",
        15, 0, true, MealType.LUNCH, "حان موعد قياس السكر بعد الغداء بساعتين",
    ),
    BEFORE_DINNER(
        ReadingPeriod.BEFORE_DINNER, "قبل العشاء", "قبل عشاء",
        19, 30, false, MealType.DINNER, "حان موعد قياس السكر قبل العشاء",
    ),
    AFTER_DINNER(
        ReadingPeriod.AFTER_DINNER, "بعد العشاء بساعتين", "بعد عشاء",
        21, 30, true, MealType.DINNER, "حان موعد قياس السكر بعد العشاء بساعتين",
    ),
    BEFORE_SLEEP(
        ReadingPeriod.BEFORE_SLEEP, "قبل النوم", "قبل نوم",
        23, 0, false, null, "حان موعد قياس السكر قبل النوم",
    );

    val defaultMinutesOfDay: Int get() = defaultHour * 60 + defaultMinute
}

enum class HomeCardId(val labelAr: String) {
    TIR_SUMMARY("الوقت داخل النطاق وملخص اليوم"),
    MINI_CHART("منحنى السكر السريع"),
    QUICK_ACTIONS("الأزرار السريعة"),
    TODAY_LOGS("الوجبات والأدوية والنشاط"),
    ALERTS_APPOINTMENT("التنبيهات والموعد القادم"),
}
