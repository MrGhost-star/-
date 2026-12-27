package com.example.domain.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.SukkariApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives documented local broadcasts emitted by Juggluco (glucodata.Minute / BgEstimate).
 * Safely executes persistence off the main thread using goAsync().
 */
class JugglucoBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != JugglucoLocalBridge.ACTION_GLUCODATA_MINUTE &&
            action != JugglucoLocalBridge.ACTION_XDRIP_BG_ESTIMATE
        ) {
            return
        }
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
