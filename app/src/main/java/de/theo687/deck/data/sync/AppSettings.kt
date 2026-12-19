package de.theo687.deck.data.sync

import android.content.SharedPreferences

data class SettingsState(
    val syncEnabled: Boolean = true,
    val intervalMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
    /** "Dark" (Standard, Dunkelmodus zuerst), "Light" oder "System". */
    val themeMode: String = "Dark",
)

/** Einstellungen für Hintergrund-Sync und Benachrichtigungen (SharedPreferences). */
class AppSettings(private val prefs: SharedPreferences) {
    fun load() = SettingsState(
        syncEnabled = prefs.getBoolean("sync", true),
        intervalMinutes = prefs.getInt("interval", 15),
        notificationsEnabled = prefs.getBoolean("notify", true),
        themeMode = prefs.getString("theme", "Dark") ?: "Dark",
    )

    fun save(s: SettingsState) {
        prefs.edit().putBoolean("sync", s.syncEnabled).putInt("interval", s.intervalMinutes).putBoolean("notify", s.notificationsEnabled).putString("theme", s.themeMode).apply()
    }
}
