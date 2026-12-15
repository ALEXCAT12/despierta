// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** Vuelve a levantar el aviso y el servicio después de reiniciar el móvil. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!SettingsStore(context).enabled) return
        runCatching { LockForegroundService.start(context) }

        val missing = mutableListOf<String>()
        val store = SettingsStore(context)
        if (store.monitorMode == SettingsStore.MODE_USAGE) {
            if (!Permissions.hasUsageStatsPermission(context)) missing += "acceso a datos de uso"
        } else if (!Permissions.isAccessibilityEnabled(context)) {
            missing += "accesibilidad"
        }
        if (!Settings.canDrawOverlays(context)) missing += "mostrar sobre otras apps"
        if (!Permissions.hasNotificationPermission(context)) missing += "notificaciones"

        if (missing.isNotEmpty()) {
            createChannel(context)
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val text = "Faltan permisos: ${missing.joinToString(", ")}. Abre Despierta para reactivarlos."
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle("Despierta necesita permisos")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Permisos de Despierta",
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Avisos cuando falta algún permiso" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "despierta_permisos"
        const val NOTIFICATION_ID = 2
    }
}
