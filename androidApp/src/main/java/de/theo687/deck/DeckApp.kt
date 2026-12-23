package de.theo687.deck

import android.app.Application
import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.SharedPreferencesStore
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.auth.CredentialStore
import de.theo687.deck.data.local.deckDatabase
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.data.sync.AppSettings
import de.theo687.deck.data.sync.Notifier
import de.theo687.deck.data.sync.SyncScheduler

class DeckApp : Application() {
    val meta by lazy { getSharedPreferences("meta", MODE_PRIVATE) }
    val metaStore by lazy { SharedPreferencesStore(meta) }
    val settings by lazy { AppSettings(SharedPreferencesStore(getSharedPreferences("settings", MODE_PRIVATE))) }
    val credentialStore by lazy { CredentialStore(this) }
    val database by lazy { deckDatabase(this) }

    fun repository(credentials: Credentials) = DeckRepository(DeckApi(credentials), database.dao(), metaStore, credentials.loginName)

    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        SyncScheduler.apply(this, settings.load(), loggedIn = credentialStore.load() != null)
    }
}
