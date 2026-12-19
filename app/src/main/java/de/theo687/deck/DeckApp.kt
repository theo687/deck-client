package de.theo687.deck

import android.app.Application
import androidx.room.Room
import de.theo687.deck.data.auth.CredentialStore
import de.theo687.deck.data.local.DeckDatabase

class DeckApp : Application() {
    val meta by lazy { getSharedPreferences("meta", MODE_PRIVATE) }
    val credentialStore by lazy { CredentialStore(this) }
    val database by lazy { Room.databaseBuilder(this, DeckDatabase::class.java, "deck.db").fallbackToDestructiveMigration().build() }
}
