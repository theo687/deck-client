package de.theo687.deck.data

import android.content.SharedPreferences

class SharedPreferencesStore(private val prefs: SharedPreferences) : KeyValueStore {
    override fun getBoolean(key: String, fallback: Boolean) = prefs.getBoolean(key, fallback)
    override fun getInt(key: String, fallback: Int) = prefs.getInt(key, fallback)
    override fun getLong(key: String, fallback: Long) = prefs.getLong(key, fallback)
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    override fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    override fun putLong(key: String, value: Long) = prefs.edit().putLong(key, value).apply()
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    override fun clear() = prefs.edit().clear().apply()
}
