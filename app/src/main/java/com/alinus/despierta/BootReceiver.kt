package com.alinus.despierta

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Vuelve a levantar el aviso y el servicio después de reiniciar el móvil. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!SettingsStore(context).enabled) return
        runCatching { LockForegroundService.start(context) }
    }
}
