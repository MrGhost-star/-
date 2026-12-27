package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.db.MedicationEntity
import com.example.data.db.ReminderEntity
import com.example.data.model.ScheduleSlot
import com.example.data.prefs.UserSettings
import java.util.Calendar
import java.util.TimeZone

/**
 * Schedules real local Android notifications using AlarmManager.setAndAllowWhileIdle
 * (safe on Android 12–15 without requiring restricted exact-alarm crash paths).
 * Covers:
 * 1) All 7 customizable glucose schedule slots (plus dynamic post-meal +2h alarms).
 * 2) Active medication intake reminders ("حان موعد تناول الدواء: ...").
 * 3) Custom user reminders from the Reminders screen.
 */
class ReminderScheduler(private val context: Context) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun scheduleAll(
        settings: UserSettings,
        medications: List<MedicationEntity>,
        customReminders: List<ReminderEntity>,
    ) {
        ScheduleSlot.entries.forEach { slot ->
            val enabled = slot.name in settings.enabledScheduleSlots &&
                slot.name in settings.scheduleSlotReminders
            if (enabled) {
                val mins = settings.minutesForSlot(slot)
                scheduleDailySlotReminder(
                    slot = slot,
                    hour = mins / 60,
                    minute = mins % 60,
                    tzId = settings.travelTimeZoneId,
                )
            } else {
                cancelRequest(slotRequestCode(slot))
            }
        }

        // Medication reminders
        medications.forEach { med ->
            val reqCode = medicationRequestCode(med.id)
            if (settings.medicationRemindersEnabled && med.isActive) {
                val (hour, minute) = parseArabicTimeLabel(med.scheduledTimeLabel)
                val nextTrigger = nextDailyTriggerMillis(hour, minute, settings.travelTimeZoneId)
                scheduleSingleAlarm(
                    requestCode = reqCode,
                    triggerAtMillis = nextTrigger,
                    title = "حان موعد تناول الدواء: ${med.name}",
                    body = buildString {
                        if (med.prescribedDose.isNotBlank()) append("الجرعة الموصوفة: ${med.prescribedDose}. ")
                        append("اضغط لتسجيل تناول الدواء في يومياتك.")
                    },
                    kind = KIND_MEDICATION,
                    refKey = med.id.toString(),
                    repeatHour = hour,
                    repeatMinute = minute,
                    tzId = settings.travelTimeZoneId,
                )
            } else {
                cancelRequest(reqCode)
            }
        }

        // Custom reminders
        customReminders.forEach { rem ->
            val reqCode = customReminderRequestCode(rem.id)
            if (rem.isEnabled) {
                val nextTrigger = nextCustomReminderTriggerMillis(
                    rem.hour,
                    rem.minute,
                    rem.repeatDaysLabel,
                    settings.travelTimeZoneId,
                )
                if (nextTrigger != null) {
                    scheduleSingleAlarm(
                        requestCode = reqCode,
                        triggerAtMillis = nextTrigger,
                        title = "تذكير (${rem.category}): ${rem.title}",
                        body = "موعد التذكير حسب أيام الأسبوع المحددة في تطبيق سُكّري.",
                        kind = KIND_CUSTOM,
                        refKey = rem.id.toString(),
                        repeatHour = rem.hour,
                        repeatMinute = rem.minute,
                        tzId = settings.travelTimeZoneId,
                        repeatDaysLabel = rem.repeatDaysLabel,
                    )
                } else {
                    // Do not silently turn an unrecognized repeat label into a daily reminder.
                    cancelRequest(reqCode)
                }
            } else {
                cancelRequest(reqCode)
            }
        }
    }

    fun scheduleDailySlotReminder(
        slot: ScheduleSlot,
        hour: Int,
        minute: Int,
        tzId: String,
    ) {
        val nextTrigger = nextDailyTriggerMillis(hour, minute, tzId)
        scheduleSingleAlarm(
            requestCode = slotRequestCode(slot),
            triggerAtMillis = nextTrigger,
            title = slot.reminderTitleAr,
            body = "افتح جدول قياسات السكر في سُكّري لتسجيل قراءة «${slot.labelAr}».",
            kind = KIND_GLUCOSE_SLOT,
            refKey = slot.name,
            repeatHour = hour,
            repeatMinute = minute,
            tzId = tzId,
        )
    }

    fun schedulePostMealTwoHourReminder(
        slot: ScheduleSlot,
        mealTimestampMillis: Long,
        mealName: String,
    ) {
        val trigger = mealTimestampMillis + 2 * 3600_000L
        if (trigger <= System.currentTimeMillis() + 30_000L) return
        scheduleSingleAlarm(
            requestCode = postMealRequestCode(slot),
            triggerAtMillis = trigger,
            title = slot.reminderTitleAr,
            body = "مضى ساعتان على وجبة «$mealName» — سجل قراءة «${slot.labelAr}» الآن.",
            kind = KIND_POST_MEAL_ONCE,
            refKey = slot.name,
            repeatHour = -1,
            repeatMinute = -1,
            tzId = "",
        )
    }

    fun scheduleSnooze(
        originalRequestCode: Int,
        title: String,
        body: String,
        minutes: Int = 15,
    ) {
        val trigger = System.currentTimeMillis() + minutes * 60_000L
        scheduleSingleAlarm(
            requestCode = originalRequestCode + 20_000,
            triggerAtMillis = trigger,
            title = "$title (مؤجل)",
            body = body,
            kind = KIND_SNOOZE,
            refKey = originalRequestCode.toString(),
            repeatHour = -1,
            repeatMinute = -1,
            tzId = "",
        )
    }

    fun scheduleSingleAlarm(
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        kind: String,
        refKey: String,
        repeatHour: Int,
        repeatMinute: Int,
        tzId: String,
        repeatDaysLabel: String = "يومياً",
    ) {
        val am = alarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_REQ_CODE, requestCode)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_REF_KEY, refKey)
            putExtra(EXTRA_REPEAT_HOUR, repeatHour)
            putExtra(EXTRA_REPEAT_MINUTE, repeatMinute)
            putExtra(EXTRA_TZ_ID, tzId)
            putExtra(EXTRA_REPEAT_DAYS, repeatDaysLabel)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (_: SecurityException) {
            // Gracefully ignore if restricted by system policy
        }
    }

    fun cancelRequest(requestCode: Int) {
        val am = alarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun nextDailyTriggerMillis(hour: Int, minute: Int, tzId: String): Long {
        val tz = TimeZone.getTimeZone(tzId.ifBlank { "Asia/Riyadh" })
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance(tz).apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun nextCustomReminderTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysLabel: String,
        tzId: String,
    ): Long? {
        val days = parseRepeatDays(repeatDaysLabel)
        if (days.isEmpty()) return null

        val tz = TimeZone.getTimeZone(tzId.ifBlank { "Asia/Riyadh" })
        val now = System.currentTimeMillis()
        for (offset in 0..7) {
            val candidate = Calendar.getInstance(tz).apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.get(Calendar.DAY_OF_WEEK) in days && candidate.timeInMillis > now + 5_000L) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    private fun parseRepeatDays(label: String): Set<Int> {
        val normalized = label.trim()
            .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
            .lowercase()
        if (normalized.isBlank() || normalized.contains("يومي") ||
            normalized.contains("كل يوم") || normalized.contains("daily") ||
            normalized.contains("every day")
        ) {
            return setOf(
                Calendar.SUNDAY, Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY,
            )
        }

        val dayNames = linkedMapOf(
            "الاحد" to Calendar.SUNDAY,
            "الاثنين" to Calendar.MONDAY,
            "الثلاثاء" to Calendar.TUESDAY,
            "الاربعاء" to Calendar.WEDNESDAY,
            "الخميس" to Calendar.THURSDAY,
            "الجمعة" to Calendar.FRIDAY,
            "السبت" to Calendar.SATURDAY,
        )
        return dayNames.filterKeys { normalized.contains(it) }.values.toSet()
    }

    fun parseArabicTimeLabel(label: String): Pair<Int, Int> {
        val clean = label.trim()
        val regex = Regex("""(\d{1,2}):(\d{2})""")
        val match = regex.find(clean) ?: return 8 to 0
        var h = match.groupValues[1].toIntOrNull() ?: 8
        val m = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val isPm = clean.contains("م") || clean.contains("PM", ignoreCase = true)
        val isAm = clean.contains("ص") || clean.contains("AM", ignoreCase = true)
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        return h.coerceIn(0, 23) to m
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.reminder.FIRE"
        const val ACTION_SNOOZE_REMINDER = "com.example.reminder.SNOOZE"
        const val EXTRA_REQ_CODE = "req_code"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        const val EXTRA_KIND = "kind"
        const val EXTRA_REF_KEY = "ref_key"
        const val EXTRA_REPEAT_HOUR = "repeat_hour"
        const val EXTRA_REPEAT_MINUTE = "repeat_minute"
        const val EXTRA_TZ_ID = "tz_id"
        const val EXTRA_REPEAT_DAYS = "repeat_days"

        const val KIND_GLUCOSE_SLOT = "GLUCOSE_SLOT"
        const val KIND_POST_MEAL_ONCE = "POST_MEAL_ONCE"
        const val KIND_MEDICATION = "MEDICATION"
        const val KIND_CUSTOM = "CUSTOM"
        const val KIND_SNOOZE = "SNOOZE"

        fun slotRequestCode(slot: ScheduleSlot): Int = 1100 + slot.ordinal
        fun postMealRequestCode(slot: ScheduleSlot): Int = 1200 + slot.ordinal
        fun medicationRequestCode(medId: Long): Int = 2000 + (medId % 8000).toInt()
        fun customReminderRequestCode(remId: Long): Int = 11000 + (remId % 8000).toInt()
    }
}
