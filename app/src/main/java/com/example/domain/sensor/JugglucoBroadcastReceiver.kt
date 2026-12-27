package com.example.domain.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.example.SukkariApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Accepts Juggluco/xDrip broadcasts only when Android can authenticate the sending UID.
 * On Android versions without sender-identity APIs, broadcasts are ignored; the local HTTP
 * bridge remains available as the compatibility path.
 */
class JugglucoBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return

        val expectedPackage = when (action) {
            JugglucoLocalBridge.ACTION_GLUCODATA_MINUTE -> "tk.glucodata"
            JugglucoLocalBridge.ACTION_XDRIP_BG_ESTIMATE -> "com.eveningoutpost.dexdrip"
            else -> return
        }

        // Sender identity APIs were added in Android 14 (API 34).
        if (Build.VERSION.SDK_INT < 34) return
        val senderPackage = runCatching { sentFromPackage }.getOrNull()
        val senderUid = runCatching { sentFromUid }.getOrDefault(Process.INVALID_UID)
        if (senderPackage != expectedPackage || senderUid == Process.INVALID_UID) return

        val uidPackages = context.packageManager.getPackagesForUid(senderUid)?.toSet().orEmpty()
        if (senderPackage !in uidPackages) return

        val app = context.applicationContext as? SukkariApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.directBridge.ingestFromBroadcast(intent)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
