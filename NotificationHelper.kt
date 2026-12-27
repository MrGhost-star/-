package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_CRITICAL = "sukkari_critical_alerts"
    const val CHANNEL_STANDARD = "sukkari_standard_alerts"
    const val CHANNEL_REMINDERS = "sukkari_reminders"
    const val CHANNEL_BRIDGE = "sukkari_sensor_bridge"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val criticalChannel = NotificationChannel(
                CHANNEL_CRITICAL,
                context.getString(R.string.notification_channel_critical_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_critical_desc)
                enableVibration(true)
                setBypassDnd(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            val standardChannel = NotificationChannel(
                CHANNEL_STANDARD,
                context.getString(R.string.notification_channel_standard_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_standard_desc)
                enableVibration(true)
            }

            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
            }

            val bridgeChannel = NotificationChannel(
                CHANNEL_BRIDGE,
                context.getString(R.string.notification_channel_bridge_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notification_channel_bridge_desc)
                setShowBadge(false)
            }

            manager.createNotificationChannel(criticalChannel)
            manager.createNotificationChannel(standardChannel)
            manager.createNotificationChannel(remindersChannel)
            manager.createNotificationChannel(bridgeChannel)
        }
    }

    fun showLocalAlert(
        context: Context,
        id: Int,
        title: String,
        body: String,
        isCritical: Boolean,
        hideSensitiveContent: Boolean = false,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val displayTitle = if (hideSensitiveContent) "تنبيه من سُكّري" else title
        val displayBody = if (hideSensitiveContent) "افتح التطبيق لعرض تفاصيل التنبيه الصحي." else body

        val notification = NotificationCompat.Builder(
            context,
            if (isCritical) CHANNEL_CRITICAL else CHANNEL_STANDARD
        )
            .setSmallIcon(R.drawable.ic_stat_sukkari)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setPriority(
                if (isCritical) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
            .setVisibility(
                if (hideSensitiveContent) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showReminderNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        snoozeIntent: PendingIntent? = null,
        hideSensitiveContent: Boolean = false,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val displayTitle = if (hideSensitiveContent) "تذكير من سُكّري" else title
        val displayBody = if (hideSensitiveContent) "افتح التطبيق لعرض التذكير المجدول." else body

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_sukkari)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(contentPending)
            .setAutoCancel(true)
        if (snoozeIntent != null) {
            builder.addAction(0, "تأجيل 15 د", snoozeIntent)
        }

        return try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun buildBridgeServiceNotification(
        context: Context,
        subtitle: String,
        stopAction: PendingIntent,
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            900,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_BRIDGE)
            .setSmallIcon(R.drawable.ic_stat_sukkari)
            .setContentTitle("سُكّري — جسر Libre 3 المحلي")
            .setContentText(subtitle)
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "إيقاف", stopAction)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
