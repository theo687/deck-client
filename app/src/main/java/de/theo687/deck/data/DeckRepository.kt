package de.theo687.deck.data

import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.DeckDao
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.data.remote.DeckApi
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

class DeckRepository(private val api: DeckApi, private val dao: DeckDao) {
    val boards = dao.observeBoards()
    val taskRows = dao.observeTaskRows()
    val assignees = dao.observeAssignees()

    /** Lädt Boards samt Stapeln und Karten und ersetzt den lokalen Stand (Archiviertes/Gelöschtes entfällt). */
    suspend fun refresh() {
        val boards = api.boards().filter { !it.archived && it.deletedAt == 0L }
        val boardEntities = boards.map { BoardEntity(it.id, it.title, it.color) }
        val stackEntities = mutableListOf<StackEntity>()
        val cardEntities = mutableListOf<CardEntity>()
        val assigneeEntities = mutableListOf<CardAssigneeEntity>()
        for (board in boards) {
            for (stack in api.stacks(board.id)) {
                stackEntities += StackEntity(stack.id, board.id, stack.title, stack.order)
                for (card in stack.cards.orEmpty()) {
                    cardEntities += CardEntity(card.id, board.id, stack.id, card.title, parseDueDay(card.duedate), card.order)
                    card.assignedUsers.forEach {
                        assigneeEntities += CardAssigneeEntity(card.id, it.participant.uid, it.participant.displayname ?: it.participant.uid)
                    }
                }
            }
        }
        dao.replaceAll(boardEntities, stackEntities, cardEntities, assigneeEntities)
    }

    companion object {
        /** „2026-12-24T00:00:00+00:00“ → Epoch-Tag in lokaler Zeitzone; ungültig/leer → null. */
        fun parseDueDay(raw: String?, zone: ZoneId = ZoneId.systemDefault()): Long? {
            if (raw.isNullOrBlank()) return null
            return runCatching { OffsetDateTime.parse(raw).atZoneSameInstant(zone).toLocalDate().toEpochDay() }
                .recoverCatching { LocalDate.parse(raw.take(10)).toEpochDay() }
                .getOrNull()
        }
    }
}
