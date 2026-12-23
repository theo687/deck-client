package de.theo687.deck.data.local

import android.content.Context
import androidx.room.Room

/** Gleiche Datei wie zuvor (databases/deck.db), bestehende Installationen behalten ihren Cache. */
fun deckDatabase(context: Context): DeckDatabase {
    val app = context.applicationContext
    return createDeckDatabase(Room.databaseBuilder<DeckDatabase>(app, app.getDatabasePath("deck.db").absolutePath))
}
