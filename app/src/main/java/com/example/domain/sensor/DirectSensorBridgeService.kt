package com.example.domain.sensor

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.example.SukkariApplication
import com.example.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Optional Foreground Service to keep local loopback polling (127.0.0.1:17580) alive on
 * aggressive OEM battery managers (such as Infinix XOS 15.1 on Android 15).
 */
class DirectSensorBridgeService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopBridgeService()
            return START_NOT_STICKY
        }

        val app = applicationContext as? SukkariApplication
        val stopIntent = Intent(this, DirectSensorBridgeService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            901,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationHelper.buildBridgeServiceNotification(
            context = this,
            subtitle = "يستمع لجسر Juggluco المحلي (127.0.0.1)",
            stopAction = stopPending,
        )

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            serviceType,
        )

        app?.directBridge?.setServiceRunning(true)

        pollJob?.cancel()
        pollJob = serviceScope.launch {
            while (isActive) {
                if (app != null) {
                    val s = app.preferences.settings.first()
                    if (s.bridgePollingEnabled) {
                        app.directBridge.pollLocalHttpServerNow(s.jugglucoPort)
                    }
                }
                delay(60_000L)
            }
        }
        return START_STICKY
    }

    private fun stopBridgeService() {
        pollJob?.cancel()
        (applicationContext as? SukkariApplication)?.directBridge?.setServiceRunning(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        stopBridgeService()
    }

    override fun onDestroy() {
        pollJob?.cancel()
        (applicationContext as? SukkariApplication)?.directBridge?.setServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.sensor.START_BRIDGE"
        const val ACTION_STOP = "com.example.sensor.STOP_BRIDGE"
        private const val NOTIFICATION_ID = 7701

        fun start(context: Context) {
            val intent = Intent(context, DirectSensorBridgeService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, DirectSensorBridgeService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }
}
