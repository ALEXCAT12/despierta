// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/** Modo de detección por accesibilidad. Se desactiva si el usuario elige "Estadísticas de uso". */
class BlockAccessibilityService : AccessibilityService() {

    private var lastBlockAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) return

        val store = SettingsStore(this)
        if (store.monitorMode != SettingsStore.MODE_ACCESSIBILITY) return
        if (!store.enabled) return
        if (System.currentTimeMillis() < store.unlockedUntil) return
        if (!ScheduleLogic.isInside(java.util.Calendar.getInstance(), store.window)) return
        if (packageName !in store.blockedPackages) return

        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 1_500L) return
        lastBlockAt = now

        store.recordBlock()
        performGlobalAction(GLOBAL_ACTION_HOME)
        BlockOverlay.show(
            context = this,
            overlayOwner = this,
            packageName = packageName,
            onExit = { performGlobalAction(GLOBAL_ACTION_HOME) }
        )
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        isConnected = false
        instance = null
        BlockOverlay.remove(this)
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        @Volatile
        var instance: BlockAccessibilityService? = null
            private set
    }
}
