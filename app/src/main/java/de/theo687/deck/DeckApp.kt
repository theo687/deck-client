package de.theo687.deck

import android.app.Application
import androidx.room.Room
import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.auth.CredentialStore
import de.theo687.deck.data.local.DeckDatabase
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.data.sync.AppSettings
import de.theo687.deck.data.sync.Notifier
import de.theo687.deck.data.sync.SyncScheduler

class DeckApp : Application() {
    val meta by lazy { getSharedPreferences("meta", MODE_PRIVATE) }
    val settings by lazy { AppSettings(getSharedPreferences("settings", MODE_PRIVATE)) }
    val credentialStore by lazy { CredentialStore(this) }
    val database by lazy { Room.databaseBuilder(this, DeckDatabase::class.java, "deck.db").fallbackToDestructiveMigration().build() }

    fun repository(credentials: Credentials) = DeckRepository(DeckApi(credentials), database.dao(), meta, credentials.loginName)

    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        SyncScheduler.apply(this, settings.load(), loggedIn = credentialStore.load() != null)
    }
}
