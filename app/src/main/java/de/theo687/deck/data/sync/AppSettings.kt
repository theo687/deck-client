package de.theo687.deck.data.sync

import android.content.SharedPreferences

data class SettingsState(
    val syncEnabled: Boolean = true,
    val intervalMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
)

/** Einstellungen für Hintergrund-Sync und Benachrichtigungen (SharedPreferences). */
class AppSettings(private val prefs: SharedPreferences) {
    fun load() = SettingsState(
        syncEnabled = prefs.getBoolean("sync", true),
        intervalMinutes = prefs.getInt("interval", 15),
        notificationsEnabled = prefs.getBoolean("notify", true),
    )

    fun save(s: SettingsState) {
        prefs.edit().putBoolean("sync", s.syncEnabled).putInt("interval", s.intervalMinutes).putBoolean("notify", s.notificationsEnabled).apply()
    }
}
