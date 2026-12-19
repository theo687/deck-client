package de.theo687.deck

import android.app.Application
import androidx.room.Room
import de.theo687.deck.data.auth.CredentialStore
import de.theo687.deck.data.local.DeckDatabase

class DeckApp : Application() {
    val credentialStore by lazy { CredentialStore(this) }
    val database by lazy { Room.databaseBuilder(this, DeckDatabase::class.java, "deck.db").build() }
}
