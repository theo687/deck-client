package de.theo687.deck.data

/** Kleiner Schlüssel-Wert-Speicher: SharedPreferences auf Android, NSUserDefaults auf iOS. */
interface KeyValueStore {
    fun getBoolean(key: String, fallback: Boolean): Boolean
    fun getInt(key: String, fallback: Int): Int
    fun getLong(key: String, fallback: Long): Long
    fun getString(key: String): String?
    fun putBoolean(key: String, value: Boolean)
    fun putInt(key: String, value: Int)
    fun putLong(key: String, value: Long)
    fun putString(key: String, value: String)
    fun clear()
}
