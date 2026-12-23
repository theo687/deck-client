package de.theo687.deck

import android.app.Application
import de.theo687.deck.data.Accounts
import de.theo687.deck.data.SharedPreferencesStore
import de.theo687.deck.data.local.DeckDatabase
import de.theo687.deck.data.local.deckDatabase
import de.theo687.deck.data.sync.AppSettings
import de.theo687.deck.data.sync.Notifier
import de.theo687.deck.data.sync.SyncScheduler

class DeckApp : Application() {
    val meta by lazy { getSharedPreferences("meta", MODE_PRIVATE) }
    val metaStore by lazy { SharedPreferencesStore(meta) }
    val settings by lazy { AppSettings(SharedPreferencesStore(getSharedPreferences("settings", MODE_PRIVATE))) }
    private val databases = mutableMapOf<Int, DeckDatabase>()

    /** Je Konto genau eine offene Datenbank im Prozess. */
    fun database(slot: Int): DeckDatabase = synchronized(databases) { databases.getOrPut(slot) { deckDatabase(this, slot) } }

    val accounts by lazy { Accounts(AndroidDeckPlatform(this)) }

    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        SyncScheduler.apply(this, settings.load(), loggedIn = accounts.active() != null)
    }
}
