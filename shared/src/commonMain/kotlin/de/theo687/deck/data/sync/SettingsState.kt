package de.theo687.deck.data.sync

data class SettingsState(
    val syncEnabled: Boolean = true,
    val intervalMinutes: Int = 15,
    val notificationsEnabled: Boolean = true,
    /** "Dark" (Standard, Dunkelmodus zuerst), "Light" oder "System". */
    val themeMode: String = "Dark",
    /** "Graphite" (Graphit + Papier, Standard) oder "Olive" (Olive + Sand). */
    val palette: String = "Graphite",
    /** Eigene Farben je Modus, z. B. {"accent": "#a9c4eb"}. */
    val colorsDark: Map<String, String> = emptyMap(),
    val colorsLight: Map<String, String> = emptyMap(),
)
