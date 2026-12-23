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
    val description: String,
    val ownerUid: String,
    val dueEpochDay: Long?,
    val position: Int,
    val done: Boolean,
    /** Label-Titel, getrennt durch \u001f. */
    val labels: String = "",
    val commentsCount: Int = 0,
)

@Entity(tableName = "card_assignees", primaryKeys = ["cardId", "uid"], indices = [Index("uid")])
data class CardAssigneeEntity(val cardId: Long, val uid: String, val displayName: String)

/** Stapel, aus dem eine Karte als erledigt markiert wurde, damit „Wieder öffnen“ dorthin zurückkehrt. */
@Entity(tableName = "prev_stacks")
data class PrevStackEntity(@PrimaryKey val cardId: Long, val stackId: Long)

/**
 * Offline-Warteschlange für Schreibzugriffe. kind = MOVE (Stapelwechsel, ggf. mit Erledigt-Status)
 * oder UPDATE (Titel, Beschreibung, Frist). Wird in Reihenfolge abgearbeitet.
 */
@Entity(tableName = "pending_ops")
data class PendingOp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val cardId: Long,
    val boardId: Long,
    val fromStackId: Long,
    val toStackId: Long,
    val position: Int,
    val setDone: Boolean?,
)

/** Erkannte Änderungen (Diff gegen den letzten Stand) und Deck-Benachrichtigungen des Servers. */
@Entity(tableName = "change_events")
data class ChangeEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long?,
    val boardTitle: String,
    val kind: String,
    val text: String,
    val createdAt: Long,
    val isRead: Boolean = false,
)
