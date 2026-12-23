package de.theo687.deck.data.sync

import android.content.SharedPreferences

/** Einstellungen für Hintergrund-Sync und Benachrichtigungen (SharedPreferences). */
class AppSettings(private val prefs: SharedPreferences) {
    fun load() = SettingsState(
        syncEnabled = prefs.getBoolean("sync", true),
        intervalMinutes = prefs.getInt("interval", 15),
        notificationsEnabled = prefs.getBoolean("notify", true),
        themeMode = prefs.getString("theme", "Dark") ?: "Dark",
        palette = prefs.getString("palette", "Graphite") ?: "Graphite",
        colorsDark = decode(prefs.getString("colors_dark", "")),
        colorsLight = decode(prefs.getString("colors_light", "")),
    )

    fun save(s: SettingsState) {
        prefs.edit().putBoolean("sync", s.syncEnabled).putInt("interval", s.intervalMinutes).putBoolean("notify", s.notificationsEnabled).putString("theme", s.themeMode).putString("palette", s.palette)
            .putString("colors_dark", encode(s.colorsDark)).putString("colors_light", encode(s.colorsLight)).apply()
    }

    private fun encode(m: Map<String, String>) = m.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun decode(raw: String?): Map<String, String> =
        raw.orEmpty().split(";").mapNotNull { p -> p.split("=").takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
}
