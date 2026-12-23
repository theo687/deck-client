package de.theo687.deck.data.local

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Prüft, dass das Room-Schema auf iOS (Bundled SQLite) erzeugt wird und die Abfragen laufen. */
class DeckDatabaseTest {
    @Test fun replaceAllAndObserve() = runTest {
        val db = createDeckDatabase(Room.inMemoryDatabaseBuilder<DeckDatabase>())
        val dao = db.dao()
        dao.replaceAll(
            boards = listOf(BoardEntity(1, "Beta", null), BoardEntity(2, "alpha", "ff0000")),
            stacks = listOf(StackEntity(10, 1, "Offen", 0)),
            cards = listOf(CardEntity(100, 1, 10, "Karte", "", "theo", null, 0, false)),
            assignees = emptyList(),
        )
        assertEquals(listOf("alpha", "Beta"), dao.observeBoards().first().map { it.title })
        assertEquals(1, dao.observeBoardStats().first().single { it.boardId == 1L }.open)
        dao.clearEverything()
        assertEquals(0, dao.allCards().size)
        db.close()
    }
}
