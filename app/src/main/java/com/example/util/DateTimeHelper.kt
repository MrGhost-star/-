package com.example.util

import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone as IcuTimeZone
import com.example.data.model.DateDisplayMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

/**
 * Cached, allocation-light date/time formatter tuned for smooth Compose scrolling and tab switches.
 */
object DateTimeHelper {
    private val arabicLocale = Locale("ar", "SA")
    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val formatterCache = ConcurrentHashMap<String, ThreadLocal<SimpleDateFormat>>()
    private val hijriCache = ConcurrentHashMap<String, String>()

    private fun getFormatter(pattern: String, tzId: String, locale: Locale = arabicLocale): SimpleDateFormat {
        val key = "$pattern|$tzId|${locale.toLanguageTag()}"
        val tl = formatterCache.getOrPut(key) {
            object : ThreadLocal<SimpleDateFormat>() {
                override fun initialValue(): SimpleDateFormat {
                    return SimpleDateFormat(pattern, locale).apply {
                        timeZone = TimeZone.getTimeZone(tzId)
                    }
                }
            }
        }
        return tl.get()!!
    }

    fun formatTime(
        millis: Long,
        timeZoneId: String = "Asia/Riyadh",
        use24Hour: Boolean = false,
    ): String {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        val locale = if (use24Hour) Locale.US else arabicLocale
        return getFormatter(pattern, timeZoneId, locale).format(Date(millis))
    }

    fun formatChartTick(
        millis: Long,
        timeZoneId: String = "Asia/Riyadh",
        use24Hour: Boolean = false,
    ): String {
        val pattern = if (use24Hour) "HH:00" else "h a"
        val locale = if (use24Hour) Locale.US else arabicLocale
        return getFormatter(pattern, timeZoneId, locale).format(Date(millis))
    }

    fun formatDayMonthShort(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        return getFormatter("d MMM", timeZoneId).format(Date(millis))
    }

    fun formatShortDateTime(
        millis: Long,
        timeZoneId: String = "Asia/Riyadh",
        use24Hour: Boolean = false,
    ): String {
        val pattern = if (use24Hour) "d MMM • HH:mm" else "d MMM • h:mm a"
        return getFormatter(pattern, timeZoneId).format(Date(millis))
    }

    fun formatGregorianDate(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        return getFormatter("EEEE، d MMMM yyyy", timeZoneId).format(Date(millis))
    }

    fun formatFullDateNumeric(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        return getFormatter("d MMMM yyyy", timeZoneId).format(Date(millis))
    }

    fun formatCompactGregorian(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        return getFormatter("yyyy/MM/dd", timeZoneId, Locale.US).format(Date(millis))
    }

    fun formatHijriDate(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        val dayKey = "${startOfDayMillis(millis, timeZoneId)}|$timeZoneId"
        return hijriCache.getOrPut(dayKey) {
            try {
                val islamic = IslamicCalendar(IcuTimeZone.getTimeZone(timeZoneId))
                islamic.timeInMillis = millis
                val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
                val monthIndex = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
                val year = islamic.get(IslamicCalendar.YEAR)
                "$day ${hijriMonths[monthIndex]} $year هـ"
            } catch (_: Exception) {
                ""
            }
        }
    }

    fun formatCompactHijri(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        val dayKey = "short|${startOfDayMillis(millis, timeZoneId)}|$timeZoneId"
        return hijriCache.getOrPut(dayKey) {
            try {
                val islamic = IslamicCalendar(IcuTimeZone.getTimeZone(timeZoneId))
                islamic.timeInMillis = millis
                val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
                val monthIndex = islamic.get(IslamicCalendar.MONTH).coerceIn(0, 11)
                "$day ${hijriMonths[monthIndex]}"
            } catch (_: Exception) {
                ""
            }
        }
    }

    fun formatTableDayLabel(millis: Long, timeZoneId: String = "Asia/Riyadh"): String {
        return getFormatter("EEE d/M", timeZoneId).format(Date(millis))
    }

    /**
     * Converts Arabic-Indic (٠-٩) and Eastern Arabic (۰-۹) digits plus decimal separators
     * to ASCII digits so numeric fields work smoothly on Arabic keyboards.
     */
    fun normalizeNumericInput(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            when (ch) {
                in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                '٫', ',' -> sb.append('.')
                '،', ' ' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDisplayDate(
        millis: Long,
        mode: DateDisplayMode,
        timeZoneId: String = "Asia/Riyadh",
    ): String {
        val greg = formatGregorianDate(millis, timeZoneId)
        val hijri = formatHijriDate(millis, timeZoneId)
        return when (mode) {
            DateDisplayMode.GREGORIAN -> greg
            DateDisplayMode.HIJRI -> hijri.ifBlank { greg }
            DateDisplayMode.BOTH -> if (hijri.isNotBlank()) "$greg  |  $hijri" else greg
        }
    }

    fun startOfDayMillis(millis: Long, timeZoneId: String = "Asia/Riyadh"): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDayMillis(millis: Long, timeZoneId: String = "Asia/Riyadh"): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun shiftDays(millis: Long, days: Int, timeZoneId: String = "Asia/Riyadh"): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        cal.timeInMillis = millis
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    fun isSameDay(a: Long, b: Long, timeZoneId: String = "Asia/Riyadh"): Boolean {
        return startOfDayMillis(a, timeZoneId) == startOfDayMillis(b, timeZoneId)
    }

    fun relativeFreshness(measuredAtMillis: Long): Pair<String, Boolean> {
        val diffMinutes = ((System.currentTimeMillis() - measuredAtMillis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMinutes < 2 -> "الآن" to false
            diffMinutes < 15 -> "منذ $diffMinutes د" to false
            diffMinutes < 60 -> "منذ $diffMinutes د (غير لحظية)" to true
            diffMinutes < 24 * 60 -> "منذ ${diffMinutes / 60} س (قديمة)" to true
            else -> "منذ ${diffMinutes / (24 * 60)} يوم (قديمة)" to true
        }
    }

    fun formatDurationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "$h س $m د"
            h > 0 -> "$h س"
            else -> "$m د"
        }
    }
}
