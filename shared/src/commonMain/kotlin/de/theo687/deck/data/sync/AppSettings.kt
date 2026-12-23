package de.theo687.deck.data.sync

import de.theo687.deck.data.KeyValueStore

/** Einstellungen für Hintergrund-Sync und Benachrichtigungen. */
class AppSettings(private val prefs: KeyValueStore) {
    fun load() = SettingsState(
        syncEnabled = prefs.getBoolean("sync", true),
        intervalMinutes = prefs.getInt("interval", 15),
        notificationsEnabled = prefs.getBoolean("notify", true),
        themeMode = prefs.getString("theme") ?: "Dark",
        palette = prefs.getString("palette") ?: "Graphite",
        colorsDark = decode(prefs.getString("colors_dark")),
        colorsLight = decode(prefs.getString("colors_light")),
    )

    fun save(s: SettingsState) {
        prefs.putBoolean("sync", s.syncEnabled)
        prefs.putInt("interval", s.intervalMinutes)
        prefs.putBoolean("notify", s.notificationsEnabled)
        prefs.putString("theme", s.themeMode)
        prefs.putString("palette", s.palette)
        prefs.putString("colors_dark", encode(s.colorsDark))
        prefs.putString("colors_light", encode(s.colorsLight))
    }

    private fun encode(m: Map<String, String>) = m.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun decode(raw: String?): Map<String, String> =
        raw.orEmpty().split(";").mapNotNull { p -> p.split("=").takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
}
