// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** Mantiene visible el estado del bloqueo y actualiza el aviso con la hora de fin. */
class LockForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var usageCursor = 0L

    private val usagePoller = object : Runnable {
        override fun run() {
            if (pollForegroundApp()) {
                val store = SettingsStore(this@LockForegroundService)
                val inWindow = store.enabled && ScheduleLogic.isInside(
                    java.util.Calendar.getInstance(), store.window
                )
                val interval = if (inWindow) USAGE_POLL_BLOCKED_MS else USAGE_POLL_IDLE_MS
                handler.postDelayed(this, interval)
            }
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            runCatching { NotificationManagerCompat.from(this@LockForegroundService).notify(NOTIFICATION_ID, buildNotification()) }
            handler.postDelayed(this, 15_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(usagePoller)
        handler.post(ticker)
        if (SettingsStore(this).monitorMode == SettingsStore.MODE_USAGE) {
            handler.post(usagePoller)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        handler.removeCallbacks(usagePoller)
        BlockOverlay.remove(this)
        super.onDestroy()
    }

    private fun pollForegroundApp(): Boolean {
        val store = SettingsStore(this)
        if (!store.enabled || store.monitorMode != SettingsStore.MODE_USAGE) {
            handler.removeCallbacks(usagePoller)
            if (BlockOverlay.isOwnedBy(this)) BlockOverlay.remove(this)
            return false
        }
        if (!Permissions.hasUsageStatsPermission(this)) return true

        val now = System.currentTimeMillis()
        val from = if (usageCursor == 0L) now - INITIAL_USAGE_LOOKBACK_MS else
            (usageCursor - USAGE_EVENT_OVERLAP_MS).coerceAtLeast(0L)
        usageCursor = now
        val events = runCatching {
            getSystemService(UsageStatsManager::class.java).queryEvents(from, now)
        }.getOrElse {
            Log.w(TAG, "No se pudieron consultar estadísticas de uso", it)
            return true
        } ?: return true

        val event = UsageEvents.Event()
        var foregroundPackage: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
            ) {
                foregroundPackage = event.packageName
            }
        }

        if (foregroundPackage != null) {
            val blockedNow = store.enabled &&
                System.currentTimeMillis() >= store.unlockedUntil &&
                ScheduleLogic.isInside(java.util.Calendar.getInstance(), store.window) &&
                foregroundPackage in store.blockedPackages
            if (blockedNow && !BlockOverlay.isOwnedBy(this)) {
                BlockOverlay.remove()
            }
            if (blockedNow && !BlockOverlay.isShowing() && Settings.canDrawOverlays(this)) {
                store.recordBlock()
                BlockOverlay.show(
                    context = this,
                    overlayOwner = this,
                    packageName = foregroundPackage,
                    onExit = { BlockOverlay.launchHomeViaActivity(this) }
                )
            } else if (!blockedNow && BlockOverlay.isOwnedBy(this)) {
                BlockOverlay.remove(this)
            }
        }
        return true
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_description)
            enableVibration(false)
            setSound(null, null)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val store = SettingsStore(this)
        val start = ScheduleLogic.formatMinutes(store.window.startMinutes)
        val end = ScheduleLogic.formatMinutes(store.window.endMinutes)
        val text = when {
            store.monitorMode == SettingsStore.MODE_USAGE && !Permissions.hasUsageStatsPermission(this) ->
                "Modo sin accesibilidad: falta conceder acceso a datos de uso."
            store.monitorMode == SettingsStore.MODE_ACCESSIBILITY && !Permissions.isAccessibilityEnabled(this) ->
                "Bloqueo pausado: la accesibilidad está desactivada. Toca para reactivar."
            store.unlockedUntil > System.currentTimeMillis() ->
                "Desbloqueado hasta las ${ScheduleLogic.formatMillis(store.unlockedUntil)}"
            else ->
                "Bloqueo de $start a $end · resuelve matemáticas para entrar antes"
        }

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "despierta_lock"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "DespiertaUsage"
        private const val USAGE_POLL_BLOCKED_MS = 1_000L
        private const val USAGE_POLL_IDLE_MS = 4_000L
        private const val INITIAL_USAGE_LOOKBACK_MS = 10_000L
        private const val USAGE_EVENT_OVERLAP_MS = 2_000L

        fun start(context: Context) {
            androidx.core.content.ContextCompat.startForegroundService(
                context,
                Intent(context, LockForegroundService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LockForegroundService::class.java))
        }
    }
}
