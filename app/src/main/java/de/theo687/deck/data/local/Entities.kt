package de.theo687.deck.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "boards")
data class BoardEntity(@PrimaryKey val id: Long, val title: String, val color: String?)

@Entity(tableName = "stacks", indices = [Index("boardId")])
data class StackEntity(@PrimaryKey val id: Long, val boardId: Long, val title: String, val position: Int)

/** [dueEpochDay] = Fälligkeitstag als Tage seit 1970 (lokale Zeit), null = ohne Datum. */
@Entity(tableName = "cards", indices = [Index("stackId"), Index("boardId")])
data class CardEntity(
    @PrimaryKey val id: Long,
    val boardId: Long,
    val stackId: Long,
    val title: String,
    val dueEpochDay: Long?,
    val position: Int,
)

@Entity(tableName = "card_assignees", primaryKeys = ["cardId", "uid"], indices = [Index("uid")])
data class CardAssigneeEntity(val cardId: Long, val uid: String, val displayName: String)
