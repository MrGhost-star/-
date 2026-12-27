package com.example.domain.analytics

import com.example.data.db.ActivityLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.SleepLogEntity
import com.example.data.model.GlucoseSource
import com.example.data.prefs.UserSettings
import com.example.util.DateTimeHelper
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.pow
import kotlin.math.sqrt

data class GlucoseSummaryStats(
    val count: Int,
    val distinctDays: Int,
    val averageMgDl: Double?,
    val minMgDl: Double?,
    val maxMgDl: Double?,
    val tirPercent: Double?,
    val abovePercent: Double?,
    val belowPercent: Double?,
    val urgentBelowPercent: Double?,
    val stdDevMgDl: Double?,
    val cvPercent: Double?,
    val gmiPercent: Double?, // Shown ONLY when distinctDays >= 14 and count >= 14
    val gapCount: Int,
    val dataSufficiencyNote: String,
)

data class PeriodComparison(
    val label: String,
    val currentAvgMgDl: Double?,
    val previousAvgMgDl: Double?,
    val currentCount: Int,
    val previousCount: Int,
)

data class PatternInsight(
    val title: String,
    val detail: String,
    val sampleInfo: String,
)

data class MealGlucoseImpact(
    val meal: MealEntity,
    val preReading: GlucoseReadingEntity?,
    val postReading: GlucoseReadingEntity?,
    val deltaMgDl: Double?,
)

data class LowGlucoseEpisode(
    val startMillis: Long,
    val endMillis: Long,
    val lowestMgDl: Double,
    val readingCount: Int,
    val durationMinutes: Int,
    val isContinuousEpisode: Boolean, // true if >=2 consecutive low readings within 45 min
    val timeOfDayLabel: String,
)

data class DailySegmentStats(
    val segmentLabel: String,
    val count: Int,
    val averageMgDl: Double?,
    val highCount: Int,
    val lowCount: Int,
)

data class WeekdayAverage(
    val dayLabel: String,
    val count: Int,
    val averageMgDl: Double?,
)

data class IqrStats(
    val q1MgDl: Double,
    val medianMgDl: Double,
    val q3MgDl: Double,
    val iqrMgDl: Double,
)

data class SleepMorningComparison(
    val goodSleepAvgMgDl: Double?,
    val goodSleepDays: Int,
    val shortSleepAvgMgDl: Double?,
    val shortSleepDays: Int,
)

object GlucoseAnalyticsEngine {
    /** Average of the latest populated daily schedule slots; empty slots do not count. */
    fun computeDailyScheduleAverageMgDl(slotValues: List<Double?>): Double? =
        slotValues.filterNotNull().filter { it.isFinite() }
            .takeIf { it.isNotEmpty() }
            ?.average()

    private const val MAX_CGM_GAP_MILLIS = 15L * 60L * 1000L

    private data class TimeWeightedSensorStats(
        val tirPercent: Double,
        val abovePercent: Double,
        val belowPercent: Double,
        val urgentBelowPercent: Double,
        val weightedMeanMgDl: Double,
        val coveredMinutes: Double,
        val coveragePercent: Double,
        val spanMillis: Long,
    )

    /**
     * Integrates the linear segments between consecutive CGM samples.
     * Segments wider than 15 minutes are treated as missing coverage, not interpolated.
     */
    private fun computeTimeWeightedSensorStats(
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): TimeWeightedSensorStats? {
        if (readings.size < 2) return null
        val spanMillis = readings.last().measuredAtMillis - readings.first().measuredAtMillis
        if (spanMillis <= 0L) return null

        var coveredMillis = 0.0
        var inRangeMillis = 0.0
        var aboveMillis = 0.0
        var belowMillis = 0.0
        var urgentBelowMillis = 0.0
        var glucoseArea = 0.0

        readings.zipWithNext().forEach { (left, right) ->
            val deltaMillis = right.measuredAtMillis - left.measuredAtMillis
            if (deltaMillis <= 0L || deltaMillis > MAX_CGM_GAP_MILLIS) return@forEach

            val start = left.valueMgDl
            val end = right.valueMgDl
            val duration = deltaMillis.toDouble()
            coveredMillis += duration
            glucoseArea += ((start + end) / 2.0) * duration

            val cuts = mutableListOf(0.0, 1.0)
            val difference = end - start
            if (difference != 0.0) {
                listOf(
                    settings.urgentLowMgDl,
                    settings.targetLowMgDl,
                    settings.targetHighMgDl,
                ).forEach { threshold ->
                    val t = (threshold - start) / difference
                    if (t > 0.0 && t < 1.0) cuts.add(t)
                }
            }
            val sortedCuts = cuts.distinct().sorted()
            sortedCuts.zipWithNext().forEach { (from, to) ->
                val segmentDuration = duration * (to - from)
                val midpointValue = start + difference * ((from + to) / 2.0)
                when {
                    midpointValue < settings.urgentLowMgDl -> {
                        urgentBelowMillis += segmentDuration
                        belowMillis += segmentDuration
                    }
                    midpointValue < settings.targetLowMgDl -> belowMillis += segmentDuration
                    midpointValue > settings.targetHighMgDl -> aboveMillis += segmentDuration
                    else -> inRangeMillis += segmentDuration
                }
            }
        }

        if (coveredMillis <= 0.0) return null
        val coverage = (coveredMillis / spanMillis.toDouble() * 100.0).coerceIn(0.0, 100.0)
        return TimeWeightedSensorStats(
            tirPercent = inRangeMillis / coveredMillis * 100.0,
            abovePercent = aboveMillis / coveredMillis * 100.0,
            belowPercent = belowMillis / coveredMillis * 100.0,
            urgentBelowPercent = urgentBelowMillis / coveredMillis * 100.0,
            weightedMeanMgDl = glucoseArea / coveredMillis,
            coveredMinutes = coveredMillis / 60_000.0,
            coveragePercent = coverage,
            spanMillis = spanMillis,
        )
    }

    fun computeStats(
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): GlucoseSummaryStats {
        if (readings.isEmpty()) {
            return GlucoseSummaryStats(
                count = 0,
                distinctDays = 0,
                averageMgDl = null,
                minMgDl = null,
                maxMgDl = null,
                tirPercent = null,
                abovePercent = null,
                belowPercent = null,
                urgentBelowPercent = null,
                stdDevMgDl = null,
                cvPercent = null,
                gmiPercent = null,
                gapCount = 0,
                dataSufficiencyNote = "لا توجد قراءات في هذه الفترة بعد. سجّل قراءاتك لبدء التحليل الحقيقي.",
            )
        }
        val values = readings.map { it.valueMgDl }
        val count = values.size
        val distinctDays = readings
            .map { DateTimeHelper.startOfDayMillis(it.measuredAtMillis, settings.travelTimeZoneId) }
            .distinct()
            .size
        val avg = values.average()
        val min = values.minOrNull()
        val max = values.maxOrNull()
        val variance = values.sumOf { (it - avg).pow(2) } / count
        val sd = sqrt(variance)
        val cv = if (avg > 0) (sd / avg) * 100.0 else 0.0

        // Time-in-range is computed only from sensor-derived CGM points, never sparse manual entries.
        // Only records received from the configured CGM bridge can contribute to TIR/GMI.
        // User-imported CSV rows are unverified and must not be presented as sensor coverage.
        val sensorReadings = readings
            .filter { it.source == GlucoseSource.SENSOR_DIRECT.name }
            .distinctBy { it.measuredAtMillis }
            .sortedBy { it.measuredAtMillis }
        val sensorDistinctDays = sensorReadings
            .map { DateTimeHelper.startOfDayMillis(it.measuredAtMillis, settings.travelTimeZoneId) }
            .distinct()
            .size
        val sensorStats = computeTimeWeightedSensorStats(sensorReadings, settings)
        val gmi = if (
            sensorStats != null &&
            sensorDistinctDays >= 14 &&
            sensorStats.coveragePercent >= 70.0 &&
            sensorStats.spanMillis >= 14L * 24L * 60L * 60L * 1000L
        ) {
            3.31 + (0.02392 * sensorStats.weightedMeanMgDl)
        } else {
            null
        }

        val sorted = sensorReadings
        var gaps = 0
        for (i in 1 until sorted.size) {
            val diffMillis = sorted[i].measuredAtMillis - sorted[i - 1].measuredAtMillis
            if (diffMillis > MAX_CGM_GAP_MILLIS) gaps++
        }

        val note = when {
            sensorStats == null ->
                "لا توجد بيانات مستشعر متصلة كافية لحساب TIR. القراءات اليدوية أو المستوردة لا تُعامل كتغطية CGM موثوقة."
            sensorStats.coveragePercent < 70.0 ->
                "تغطية بيانات المستشعر منخفضة (${sensorStats.coveragePercent.toInt()}%). عُرض TIR للمدة المغطاة فقط، ولم يُعرض GMI."
            sensorDistinctDays < 14 || sensorStats.spanMillis < 14L * 24L * 60L * 60L * 1000L ->
                "تحليل زمني للقراءات المستشعرة المغطاة. لا تتوفر مدة 14 يومًا مع تغطية كافية لعرض GMI."
            else ->
                "TIR محسوب زمنيًا من بيانات المستشعر المباشرة خلال ${sensorStats.coveredMinutes.toInt()} دقيقة مغطاة، مع استبعاد الفجوات الأكبر من 15 دقيقة."
        }

        return GlucoseSummaryStats(
            count = count,
            distinctDays = distinctDays,
            averageMgDl = avg,
            minMgDl = min,
            maxMgDl = max,
            tirPercent = sensorStats?.tirPercent,
            abovePercent = sensorStats?.abovePercent,
            belowPercent = sensorStats?.belowPercent,
            urgentBelowPercent = sensorStats?.urgentBelowPercent,
            stdDevMgDl = sd,
            cvPercent = cv,
            gmiPercent = gmi,
            gapCount = gaps,
            dataSufficiencyNote = note,
        )
    }

    fun computeComparisons(
        readings: List<GlucoseReadingEntity>,
        activities: List<ActivityLogEntity>,
        tzId: String = "Asia/Riyadh",
    ): List<PeriodComparison> {
        val now = System.currentTimeMillis()
        val todayStart = DateTimeHelper.startOfDayMillis(now, tzId)
        val yesterdayStart = DateTimeHelper.shiftDays(todayStart, -1, tzId)
        val weekStart = DateTimeHelper.shiftDays(todayStart, -6, tzId)
        val prevWeekStart = DateTimeHelper.shiftDays(todayStart, -13, tzId)

        val today = readings.filter { it.measuredAtMillis >= todayStart }
        val yesterday = readings.filter { it.measuredAtMillis in yesterdayStart until todayStart }
        val thisWeek = readings.filter { it.measuredAtMillis >= weekStart }
        val prevWeek = readings.filter { it.measuredAtMillis in prevWeekStart until weekStart }

        val activeDays = activities
            .map { DateTimeHelper.startOfDayMillis(it.startTimeMillis, tzId) }
            .toSet()
        val activeDayReadings = readings.filter {
            DateTimeHelper.startOfDayMillis(it.measuredAtMillis, tzId) in activeDays
        }
        val restDayReadings = readings.filter {
            DateTimeHelper.startOfDayMillis(it.measuredAtMillis, tzId) !in activeDays
        }

        return listOf(
            PeriodComparison(
                label = "اليوم مقابل الأمس",
                currentAvgMgDl = today.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                previousAvgMgDl = yesterday.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                currentCount = today.size,
                previousCount = yesterday.size,
            ),
            PeriodComparison(
                label = "آخر 7 أيام مقابل السابقة",
                currentAvgMgDl = thisWeek.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                previousAvgMgDl = prevWeek.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                currentCount = thisWeek.size,
                previousCount = prevWeek.size,
            ),
            PeriodComparison(
                label = "أيام النشاط مقابل أيام الراحة",
                currentAvgMgDl = activeDayReadings.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                previousAvgMgDl = restDayReadings.takeIf { it.isNotEmpty() }?.map { it.valueMgDl }?.average(),
                currentCount = activeDayReadings.size,
                previousCount = restDayReadings.size,
            ),
        )
    }

    fun detectPatterns(
        readings: List<GlucoseReadingEntity>,
        meals: List<MealEntity>,
        medLogs: List<MedicationLogEntity>,
        settings: UserSettings,
    ): List<PatternInsight> {
        val insights = mutableListOf<PatternInsight>()
        if (readings.size < 5) {
            insights.add(
                PatternInsight(
                    title = "بانتظار المزيد من القراءات",
                    detail = "يتطلب اكتشاف الأنماط المتكررة 5 قراءات على الأقل حتى لا يقدم سُكّري استنتاجات غير دقيقة.",
                    sampleInfo = "المتوفر حالياً: ${readings.size} قراءات",
                )
            )
            return insights
        }

        val afterDinner = readings.filter { it.period == "AFTER_DINNER" }
        val highAfterDinner = afterDinner.count { it.valueMgDl > settings.targetHighMgDl }
        if (afterDinner.size >= 3 && highAfterDinner >= 2) {
            insights.add(
                PatternInsight(
                    title = "نمط ارتفاعات بعد العشاء",
                    detail = "لاحظ سُكّري تكرار قراءات أعلى من النطاق بعد العشاء. هذا نمط يستحق المراجعة مع طبيبك ولا يثبت أن الوجبة هي السبب الوحيد.",
                    sampleInfo = "اعتمد على $highAfterDinner من أصل ${afterDinner.size} قراءات بعد العشاء",
                )
            )
        }

        val lows = readings.filter { it.valueMgDl < settings.targetLowMgDl }
        if (lows.size >= 2) {
            insights.add(
                PatternInsight(
                    title = "تكرار قراءات منخفضة",
                    detail = "سُجّلت قراءات أقل من الحد المستهدف (${settings.unit.format(settings.targetLowMgDl)}). يُنصح بمناقشة توقيتها والأعراض المصاحبة مع الطبيب.",
                    sampleInfo = "عدد القراءات المنخفضة: ${lows.size} من ${readings.size}",
                )
            )
        }

        val fasting = readings.filter { it.period == "FASTING" || it.period == "BEFORE_BREAKFAST" }
        if (fasting.size >= 3) {
            val fAvg = fasting.map { it.valueMgDl }.average()
            insights.add(
                PatternInsight(
                    title = "متوسط قراءات الصائم",
                    detail = "متوسط قراءات الصيام المسجلة هو ${settings.unit.format(fAvg)} ${settings.unit.labelAr}.",
                    sampleInfo = "اعتمد على ${fasting.size} قراءة صائم",
                )
            )
        }

        if (meals.size >= 3) {
            val avgCarbs = meals.map { it.carbsGrams }.average()
            insights.add(
                PatternInsight(
                    title = "متوسط الكربوهيدرات بالوجبات",
                    detail = "متوسط الكربوهيدرات التقديري في وجباتك المسجلة هو ${avgCarbs.toInt()} جم للوجبة.",
                    sampleInfo = "اعتمد على ${meals.size} وجبة مسجلة",
                )
            )
        }

        if (medLogs.isNotEmpty()) {
            val taken = medLogs.count { it.action == "TAKEN" }
            val missed = medLogs.count { it.action == "MISSED" }
            val total = taken + missed
            if (total > 0) {
                val pct = (taken * 100) / total
                insights.add(
                    PatternInsight(
                        title = "انتظام تسجيل الأدوية",
                        detail = "نسبة تسجيل تناول الجرعات $pct% ($taken تم تناولها مقابل $missed تم تفويتها).",
                        sampleInfo = "اعتمد على $total تسجيل دواء",
                    )
                )
            }
        }

        if (insights.isEmpty()) {
            insights.add(
                PatternInsight(
                    title = "لا توجد أنماط متكررة بارزة بعد",
                    detail = "استمر بتسجيل القراءات والوجبات والنشاط لبضعة أيام لتظهر المقارنات الدقيقة.",
                    sampleInfo = "المتوفر: ${readings.size} قراءة",
                )
            )
        }
        return insights
    }

    fun computeMealImpact(
        meals: List<MealEntity>,
        readings: List<GlucoseReadingEntity>,
    ): List<MealGlucoseImpact> {
        return meals.take(20).map { meal ->
            val pre = readings
                .filter { it.measuredAtMillis in (meal.timestampMillis - 90 * 60_000L)..meal.timestampMillis }
                .maxByOrNull { it.measuredAtMillis }
            val post = readings
                .filter { it.measuredAtMillis in (meal.timestampMillis + 45 * 60_000L)..(meal.timestampMillis + 180 * 60_000L) }
                .minByOrNull { kotlin.math.abs(it.measuredAtMillis - (meal.timestampMillis + 120 * 60_000L)) }
            val delta = if (pre != null && post != null) post.valueMgDl - pre.valueMgDl else null
            MealGlucoseImpact(meal, pre, post, delta)
        }
    }

    fun computeIqr(readings: List<GlucoseReadingEntity>): IqrStats? {
        if (readings.size < 4) return null
        val sorted = readings.map { it.valueMgDl }.sorted()
        fun percentile(p: Double): Double {
            val idx = p * (sorted.size - 1)
            val lo = idx.toInt()
            val hi = (lo + 1).coerceAtMost(sorted.lastIndex)
            val frac = idx - lo
            return sorted[lo] + (sorted[hi] - sorted[lo]) * frac
        }
        val q1 = percentile(0.25)
        val med = percentile(0.50)
        val q3 = percentile(0.75)
        return IqrStats(q1MgDl = q1, medianMgDl = med, q3MgDl = q3, iqrMgDl = q3 - q1)
    }

    /**
     * Groups consecutive low readings (< targetLow) within 45 minutes into a single continuous episode
     * to clearly distinguish isolated low readings from sustained hypoglycemia episodes.
     */
    fun detectLowEpisodes(
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): List<LowGlucoseEpisode> {
        val lows = readings.filter { it.valueMgDl < settings.targetLowMgDl }.sortedBy { it.measuredAtMillis }
        if (lows.isEmpty()) return emptyList()
        val episodes = mutableListOf<LowGlucoseEpisode>()
        var current = mutableListOf(lows.first())
        for (i in 1 until lows.size) {
            val prev = current.last()
            val r = lows[i]
            if (r.measuredAtMillis - prev.measuredAtMillis <= 45 * 60_000L) {
                current.add(r)
            } else {
                episodes.add(buildEpisode(current, settings.travelTimeZoneId))
                current = mutableListOf(r)
            }
        }
        episodes.add(buildEpisode(current, settings.travelTimeZoneId))
        return episodes.sortedByDescending { it.startMillis }
    }

    private fun buildEpisode(group: List<GlucoseReadingEntity>, tzId: String): LowGlucoseEpisode {
        val start = group.first().measuredAtMillis
        val end = group.last().measuredAtMillis
        val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply { timeInMillis = start }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val seg = segmentLabelForHour(hour)
        return LowGlucoseEpisode(
            startMillis = start,
            endMillis = end,
            lowestMgDl = group.minOf { it.valueMgDl },
            readingCount = group.size,
            durationMinutes = ((end - start) / 60_000L).toInt().coerceAtLeast(0),
            isContinuousEpisode = group.size >= 2,
            timeOfDayLabel = seg,
        )
    }

    private fun segmentLabelForHour(hour: Int): String = when (hour) {
        in 5..11 -> "الصباح"
        in 12..16 -> "الظهر"
        in 17..21 -> "المساء"
        else -> "الليل"
    }

    fun computeDailySegments(
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): List<DailySegmentStats> {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(settings.travelTimeZoneId))
        val buckets = linkedMapOf(
            "الصباح" to mutableListOf<Double>(),
            "الظهر" to mutableListOf<Double>(),
            "المساء" to mutableListOf<Double>(),
            "الليل" to mutableListOf<Double>(),
        )
        readings.forEach { r ->
            cal.timeInMillis = r.measuredAtMillis
            val seg = segmentLabelForHour(cal.get(Calendar.HOUR_OF_DAY))
            buckets[seg]?.add(r.valueMgDl)
        }
        return buckets.map { (label, vals) ->
            DailySegmentStats(
                segmentLabel = label,
                count = vals.size,
                averageMgDl = vals.takeIf { it.isNotEmpty() }?.average(),
                highCount = vals.count { it > settings.targetHighMgDl },
                lowCount = vals.count { it < settings.targetLowMgDl },
            )
        }
    }

    fun computeWeekdayAverages(
        readings: List<GlucoseReadingEntity>,
        tzId: String,
    ): List<WeekdayAverage> {
        val dayOrder = listOf(
            Calendar.SATURDAY to "السبت",
            Calendar.SUNDAY to "الأحد",
            Calendar.MONDAY to "الإثنين",
            Calendar.TUESDAY to "الثلاثاء",
            Calendar.WEDNESDAY to "الأربعاء",
            Calendar.THURSDAY to "الخميس",
            Calendar.FRIDAY to "الجمعة",
        )
        val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId))
        val map = mutableMapOf<Int, MutableList<Double>>()
        readings.forEach { r ->
            cal.timeInMillis = r.measuredAtMillis
            map.getOrPut(cal.get(Calendar.DAY_OF_WEEK)) { mutableListOf() }.add(r.valueMgDl)
        }
        return dayOrder.map { (dow, label) ->
            val vals = map[dow].orEmpty()
            WeekdayAverage(
                dayLabel = label,
                count = vals.size,
                averageMgDl = vals.takeIf { it.isNotEmpty() }?.average(),
            )
        }
    }

    fun computeSleepMorningComparison(
        sleepLogs: List<SleepLogEntity>,
        readings: List<GlucoseReadingEntity>,
        tzId: String,
    ): SleepMorningComparison {
        val goodDays = mutableListOf<Double>()
        val shortDays = mutableListOf<Double>()
        sleepLogs.forEach { s ->
            val dayStart = DateTimeHelper.startOfDayMillis(s.timestampMillis, tzId)
            val morningReadings = readings.filter {
                DateTimeHelper.startOfDayMillis(it.measuredAtMillis, tzId) == dayStart &&
                    (it.period == "FASTING" || it.period == "BEFORE_BREAKFAST")
            }
            if (morningReadings.isNotEmpty()) {
                val avg = morningReadings.map { it.valueMgDl }.average()
                if (s.durationMinutes >= 420) goodDays.add(avg) else shortDays.add(avg)
            }
        }
        return SleepMorningComparison(
            goodSleepAvgMgDl = goodDays.takeIf { it.isNotEmpty() }?.average(),
            goodSleepDays = goodDays.size,
            shortSleepAvgMgDl = shortDays.takeIf { it.isNotEmpty() }?.average(),
            shortSleepDays = shortDays.size,
        )
    }
}
