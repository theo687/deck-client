package de.theo687.deck.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineDispatcher

/** Gemeinsame Konfiguration; den plattformspezifischen [builder] liefern androidMain und iosMain. */
fun createDeckDatabase(builder: RoomDatabase.Builder<DeckDatabase>): DeckDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(queryDispatcher)
    .fallbackToDestructiveMigration(dropAllTables = true)
    .build()

/** Dispatcher für blockierende SQLite-Aufrufe; Dispatchers.IO ist im gemeinsamen Code nicht zugänglich. */
internal expect val queryDispatcher: CoroutineDispatcher
