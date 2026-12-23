package de.theo687.deck.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/** Gemeinsame Konfiguration; den plattformspezifischen [builder] liefern androidMain und iosMain. */
fun createDeckDatabase(builder: RoomDatabase.Builder<DeckDatabase>): DeckDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .fallbackToDestructiveMigration(dropAllTables = true)
    .build()
