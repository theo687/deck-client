package de.theo687.deck.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Flache Zeile für die Aufgaben-Ansicht (Karte + Stapel + Board). */
data class TaskRow(
    val cardId: Long,
    val title: String,
    val dueEpochDay: Long?,
    val boardId: Long,
    val boardTitle: String,
    val stackTitle: String,
)

@Dao
abstract class DeckDao {
    @Query("SELECT * FROM boards ORDER BY title COLLATE NOCASE")
    abstract fun observeBoards(): Flow<List<BoardEntity>>

    @Query(
        """SELECT c.id AS cardId, c.title AS title, c.dueEpochDay AS dueEpochDay,
                  b.id AS boardId, b.title AS boardTitle, s.title AS stackTitle
           FROM cards c JOIN stacks s ON s.id = c.stackId JOIN boards b ON b.id = c.boardId
           ORDER BY c.dueEpochDay IS NULL, c.dueEpochDay, c.title COLLATE NOCASE""",
    )
    abstract fun observeTaskRows(): Flow<List<TaskRow>>

    @Query("SELECT * FROM card_assignees")
    abstract fun observeAssignees(): Flow<List<CardAssigneeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertBoards(items: List<BoardEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertStacks(items: List<StackEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertCards(items: List<CardEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun insertAssignees(items: List<CardAssigneeEntity>)
    @Query("DELETE FROM boards") abstract suspend fun clearBoards()
    @Query("DELETE FROM stacks") abstract suspend fun clearStacks()
    @Query("DELETE FROM cards") abstract suspend fun clearCards()
    @Query("DELETE FROM card_assignees") abstract suspend fun clearAssignees()

    /** Ersetzt den gesamten Bestand atomar durch den frisch geladenen Server-Stand. */
    @Transaction
    open suspend fun replaceAll(
        boards: List<BoardEntity>,
        stacks: List<StackEntity>,
        cards: List<CardEntity>,
        assignees: List<CardAssigneeEntity>,
    ) {
        clearAssignees(); clearCards(); clearStacks(); clearBoards()
        insertBoards(boards); insertStacks(stacks); insertCards(cards); insertAssignees(assignees)
    }
}

@Database(
    entities = [BoardEntity::class, StackEntity::class, CardEntity::class, CardAssigneeEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class DeckDatabase : RoomDatabase() {
    abstract fun dao(): DeckDao
}
