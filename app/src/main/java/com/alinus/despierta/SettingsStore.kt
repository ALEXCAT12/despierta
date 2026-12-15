// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/** Preferencias de la app. Todo se guarda localmente en el teléfono. */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var startHour: Int
        get() = prefs.getInt(KEY_START_HOUR, 6)
        set(value) = prefs.edit().putInt(KEY_START_HOUR, value).apply()

    var startMinute: Int
        get() = prefs.getInt(KEY_START_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_START_MINUTE, value).apply()

    var endHour: Int
        get() = prefs.getInt(KEY_END_HOUR, 8)
        set(value) = prefs.edit().putInt(KEY_END_HOUR, value).apply()

    var endMinute: Int
        get() = prefs.getInt(KEY_END_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_END_MINUTE, value).apply()

    var difficulty: String
        get() = prefs.getString(KEY_DIFFICULTY, Difficulty.MEDIA.name) ?: Difficulty.MEDIA.name
        set(value) = prefs.edit().putString(KEY_DIFFICULTY, value).apply()

    var problemCount: Int
        get() = prefs.getInt(KEY_COUNT, 3).coerceIn(1, MAX_PROBLEMS)
        set(value) = prefs.edit().putInt(KEY_COUNT, value.coerceIn(1, MAX_PROBLEMS)).apply()

    var blockedPackages: Set<String>
        get() = prefs.getStringSet(KEY_PACKAGES, null)?.toSet() ?: setOf(TIKTOK, INSTAGRAM)
        set(value) = prefs.edit().putStringSet(KEY_PACKAGES, HashSet(value)).apply()

    var unlockedUntil: Long
        get() = prefs.getLong(KEY_UNLOCKED_UNTIL, 0L)
        set(value) = prefs.edit().putLong(KEY_UNLOCKED_UNTIL, value).apply()

    /** "accessibility" o "usage": cómo se detecta la app abierta. */
    var monitorMode: String
        get() = prefs.getString(KEY_MONITOR_MODE, MODE_ACCESSIBILITY) ?: MODE_ACCESSIBILITY
        set(value) = prefs.edit().putString(KEY_MONITOR_MODE, value).apply()

    val window: TimeWindow
        get() = TimeWindow(startHour * 60 + startMinute, endHour * 60 + endMinute)

    val difficultyEnum: Difficulty
        get() = runCatching { Difficulty.valueOf(difficulty) }.getOrDefault(Difficulty.MEDIA)

    fun clearUnlock() {
        unlockedUntil = 0L
    }

    fun recordBlock() {
        val today = LocalDate.now().toString()
        val sameDay = prefs.getString(KEY_DAY, null) == today
        val previous = if (sameDay) prefs.getInt(KEY_BLOCKS, 0) else 0
        prefs.edit()
            .putString(KEY_DAY, today)
            .putInt(KEY_BLOCKS, previous + 1)
            .apply()
    }

    fun blocksToday(): Int =
        if (prefs.getString(KEY_DAY, null) == LocalDate.now().toString()) prefs.getInt(KEY_BLOCKS, 0) else 0

    companion object {
        private const val PREFS_NAME = "despierta_prefs"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_START_HOUR = "start_hour"
        private const val KEY_START_MINUTE = "start_minute"
        private const val KEY_END_HOUR = "end_hour"
        private const val KEY_END_MINUTE = "end_minute"
        private const val KEY_DIFFICULTY = "difficulty"
        private const val KEY_COUNT = "count"
        private const val KEY_PACKAGES = "packages"
        private const val KEY_UNLOCKED_UNTIL = "unlocked_until"
        private const val KEY_MONITOR_MODE = "monitor_mode"

        const val MODE_ACCESSIBILITY = "accessibility"
        const val MODE_USAGE = "usage"
        private const val KEY_DAY = "day"
        private const val KEY_BLOCKS = "blocks_today"

        const val MAX_PROBLEMS = 10
        const val TIKTOK = "com.zhiliaoapp.musically"
        const val INSTAGRAM = "com.instagram.android"
    }
}
