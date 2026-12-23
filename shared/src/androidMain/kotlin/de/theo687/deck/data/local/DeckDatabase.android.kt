package de.theo687.deck.data.local

import android.content.Context
import androidx.room.Room

/** Je Konto eine Datei; das erste nutzt wie zuvor databases/deck.db, bestehende Installationen behalten ihren Cache. */
fun deckDatabase(context: Context, slot: Int = 0): DeckDatabase {
    val app = context.applicationContext
    return createDeckDatabase(Room.databaseBuilder<DeckDatabase>(app, app.getDatabasePath(if (slot == 0) "deck.db" else "deck_$slot.db").absolutePath))
}
