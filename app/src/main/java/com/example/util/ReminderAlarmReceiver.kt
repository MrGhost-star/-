package com.example.util

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.SukkariApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val app = context.applicationContext as? SukkariApplication ?: return
        val reqCode = intent.getIntExtra(ReminderScheduler.EXTRA_REQ_CODE, 1001)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "تذكير من سُكّري"
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY) ?: "افتح التطبيق للتحقق من الموعد المجدول."

        when (intent.action) {
            ReminderScheduler.ACTION_SNOOZE_REMINDER -> {
                NotificationManagerCompat.from(context).cancel(reqCode)
                app.reminderScheduler.scheduleSnooze(reqCode, title, body, minutes = 15)
            }
            ReminderScheduler.ACTION_FIRE_REMINDER -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val settings = app.preferences.settings.first()
                        val snoozeIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                            action = ReminderScheduler.ACTION_SNOOZE_REMINDER
                            putExtra(ReminderScheduler.EXTRA_REQ_CODE, reqCode)
                            putExtra(ReminderScheduler.EXTRA_TITLE, title)
                            putExtra(ReminderScheduler.EXTRA_BODY, body)
                        }
                        val snoozePending = PendingIntent.getBroadcast(
                            context,
                            reqCode + 30_000,
                            snoozeIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        NotificationHelper.showReminderNotification(
                            context = context,
                            id = reqCode,
                            title = title,
                            body = body,
                            snoozeIntent = snoozePending,
                            hideSensitiveContent = settings.hideSensitiveNotifications,
                        )

                        // Reschedule next day for repeating daily reminders
                        val repeatHour = intent.getIntExtra(ReminderScheduler.EXTRA_REPEAT_HOUR, -1)
                        val repeatMin = intent.getIntExtra(ReminderScheduler.EXTRA_REPEAT_MINUTE, -1)
                        val repeatDays = intent.getStringExtra(ReminderScheduler.EXTRA_REPEAT_DAYS) ?: "يومياً"
                        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND).orEmpty()
                        val refKey = intent.getStringExtra(ReminderScheduler.EXTRA_REF_KEY).orEmpty()
                        val tzId = intent.getStringExtra(ReminderScheduler.EXTRA_TZ_ID).orEmpty()
                            .ifBlank { settings.travelTimeZoneId }
                        if (repeatHour in 0..23 && repeatMin in 0..59 &&
                            (kind == ReminderScheduler.KIND_GLUCOSE_SLOT ||
                                kind == ReminderScheduler.KIND_MEDICATION ||
                                kind == ReminderScheduler.KIND_CUSTOM)
                        ) {
                            val next = if (kind == ReminderScheduler.KIND_CUSTOM) {
                                app.reminderScheduler.nextCustomReminderTriggerMillis(
                                    repeatHour, repeatMin, repeatDays, tzId
                                )
                            } else {
                                app.reminderScheduler.nextDailyTriggerMillis(repeatHour, repeatMin, tzId)
                            }
                            if (next != null) {
                                app.reminderScheduler.scheduleSingleAlarm(
                                    requestCode = reqCode,
                                    triggerAtMillis = next,
                                    title = title,
                                    body = body,
                                    kind = kind,
                                    refKey = refKey,
                                    repeatHour = repeatHour,
                                    repeatMinute = repeatMin,
                                    tzId = tzId,
                                    repeatDaysLabel = repeatDays,
                                )
                            }
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? SukkariApplication ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = app.preferences.settings.first()
                val meds = app.repository.getAllMedicationsOnce()
                val rems = app.repository.getAllRemindersOnce()
                app.reminderScheduler.scheduleAll(settings, meds, rems)
            } finally {
                pending.finish()
            }
        }
    }
}
