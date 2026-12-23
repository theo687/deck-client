package de.theo687.deck.data

import android.content.SharedPreferences
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.ChangeEventEntity
import de.theo687.deck.data.sync.Kind
import de.theo687.deck.data.sync.NewEvent
import de.theo687.deck.data.sync.Snapshot
import de.theo687.deck.data.sync.diffSnapshots
import de.theo687.deck.data.local.DeckDao
import de.theo687.deck.data.local.PendingOp
import de.theo687.deck.data.local.PrevStackEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.data.remote.AttachmentDto
import de.theo687.deck.data.remote.BoardDetailDto
import de.theo687.deck.data.remote.CommentDto
import de.theo687.deck.data.remote.LabelDto
import de.theo687.deck.data.remote.UserDto
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.data.remote.DeckApiException
import de.theo687.deck.ui.tasks.isDoneStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Ergebnis von „Abhaken / Wieder öffnen“. */
sealed interface ToggleResult {
    /** [markedDone] = true: nach „Erledigt“ verschoben; false: wieder geöffnet. */
    data class Changed(val cardId: Long, val markedDone: Boolean, val targetTitle: String) : ToggleResult
    /** Das Board hat keine Spalte „Erledigt“. */
    data class NeedsDoneStack(val boardId: Long) : ToggleResult
    data object Unavailable : ToggleResult
}

class DeckRepository(
    private val api: DeckApi,
    private val dao: DeckDao,
    private val meta: SharedPreferences,
    private val me: String,
) {
    val boards = dao.observeBoards()
    val taskRows = dao.observeTaskRows()
    val assignees = dao.observeAssignees()
    val pendingCount = dao.observePendingCount()
    val boardStats = dao.observeBoardStats()
    val events = dao.observeEvents()
    val unreadEvents = dao.observeUnreadEvents()

    suspend fun markEventsRead() = dao.markEventsRead()

    fun stacks(boardId: Long) = dao.observeStacks(boardId)
    fun boardCards(boardId: Long) = dao.observeBoardCards(boardId)
    fun card(cardId: Long) = dao.observeCard(cardId)

    private val supportsDoneField get() = meta.getBoolean(KEY_DONE_FIELD, false)

    /** Sendet zuerst die Warteschlange, lädt dann Boards samt Stapeln und Karten und ersetzt den lokalen Stand. */
    suspend fun refresh(): List<NewEvent> {
        flushQueue()
        val boards = api.boards().filter { !it.archived && it.deletedAt == 0L }
        val boardEntities = boards.map { BoardEntity(it.id, it.title, it.color) }
        val stackEntities = mutableListOf<StackEntity>()
        val cardEntities = mutableListOf<CardEntity>()
        val assigneeEntities = mutableListOf<CardAssigneeEntity>()
        var doneField = false
        for (board in boards) {
            for (stack in api.stacks(board.id)) {
                stackEntities += StackEntity(stack.id, board.id, stack.title, stack.order)
                for (card in stack.cards.orEmpty()) {
                    doneField = doneField || card.supportsDoneField
                    cardEntities += CardEntity(
                        card.id, board.id, stack.id, card.title, card.description.orEmpty(), card.ownerUid,
                        parseDueDay(card.duedate), card.order, card.isDone || isDoneStack(stack.title),
                        card.labels.joinToString("\u001f") { it.title }, card.commentsCount,
                    )
                    card.assignedUsers.forEach {
                        assigneeEntities += CardAssigneeEntity(card.id, it.participant.uid, it.participant.displayname ?: it.participant.uid)
                    }
                }
            }
        }
        if (doneField) meta.edit().putBoolean(KEY_DONE_FIELD, true).apply()
        val firstSync = dao.allBoards().isEmpty()
        val events = if (firstSync) emptyList() else diffSnapshots(
            Snapshot(dao.allBoards(), dao.allStacks(), dao.allCards(), dao.allAssignees()),
            Snapshot(boardEntities, stackEntities, cardEntities, assigneeEntities),
            me,
        )
        dao.replaceAll(boardEntities, stackEntities, cardEntities, assigneeEntities)
        saveEvents(events)
        return events
    }

    /** Holt die Deck-Meldungen der Nextcloud (Zuweisung, Erwähnung, Fälligkeit). Beim ersten Mal nur Merkpunkt setzen. */
    suspend fun syncNotifications(): List<NewEvent> {
        val deck = api.notifications().filter { it.app == "deck" }
        val last = meta.getLong(KEY_NC_LAST, -1L)
        val maxId = deck.maxOfOrNull { it.id } ?: return emptyList()
        meta.edit().putLong(KEY_NC_LAST, maxOf(maxId, last)).apply()
        if (last < 0) return emptyList()
        val fresh = deck.filter { it.id > last }.sortedBy { it.id }
            .map { NewEvent(null, "Nextcloud", Kind.NEXTCLOUD, it.subject.ifBlank { it.message }) }
        saveEvents(fresh)
        return fresh
    }

    private suspend fun saveEvents(events: List<NewEvent>) {
        if (events.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.insertEvents(events.map { ChangeEventEntity(cardId = it.cardId, boardTitle = it.boardTitle, kind = it.kind, text = it.text, createdAt = now) })
        dao.trimEvents()
    }

    /** Abhaken: nach „Erledigt“ verschieben; Wieder öffnen: zurück in den vorherigen Stapel. Status und Spalte bleiben synchron. */
    suspend fun toggleDone(cardId: Long): ToggleResult {
        val card = dao.card(cardId) ?: return ToggleResult.Unavailable
        val stacks = dao.stacks(card.boardId)
        val current = stacks.firstOrNull { it.id == card.stackId } ?: return ToggleResult.Unavailable
        return if (!card.done && !isDoneStack(current.title)) {
            val doneStack = stacks.firstOrNull { isDoneStack(it.title) } ?: return ToggleResult.NeedsDoneStack(card.boardId)
            moveCard(cardId, doneStack.id)
            ToggleResult.Changed(cardId, markedDone = true, targetTitle = doneStack.title)
        } else {
            val open = stacks.filter { !isDoneStack(it.title) }
            val target = dao.prev(cardId)?.let { id -> open.firstOrNull { it.id == id } } ?: open.firstOrNull()
                ?: return ToggleResult.Unavailable
            moveCard(cardId, target.id)
            ToggleResult.Changed(cardId, markedDone = false, targetTitle = target.title)
        }
    }

    /** Verschiebt lokal sofort und stellt den Server-Abgleich in die Warteschlange. Der Erledigt-Status folgt der Zielspalte. */
    suspend fun moveCard(cardId: Long, toStackId: Long) {
        val card = dao.card(cardId) ?: return
        val to = dao.stack(toStackId) ?: return
        val from = dao.stack(card.stackId)
        val done = isDoneStack(to.title)
        if (done && from != null && !isDoneStack(from.title)) dao.setPrev(PrevStackEntity(cardId, from.id))
        val position = dao.maxPosition(toStackId) + 1
        dao.moveLocal(cardId, toStackId, position, done)
        dao.insertOp(PendingOp(kind = KIND_MOVE, cardId = cardId, boardId = card.boardId, fromStackId = card.stackId, toStackId = toStackId, position = position, setDone = done))
        runCatching { flushQueue() }
    }

    suspend fun updateCard(cardId: Long, title: String, description: String, dueEpochDay: Long?) {
        val card = dao.card(cardId) ?: return
        dao.updateLocal(cardId, title.trim(), description, dueEpochDay)
        dao.insertOp(PendingOp(kind = KIND_UPDATE, cardId = cardId, boardId = card.boardId, fromStackId = card.stackId, toStackId = card.stackId, position = card.position, setDone = null))
        runCatching { flushQueue() }
    }

    /** Nur online: legt die Karte an und lädt den Bestand neu. */
    /** Verschiebt die Karte innerhalb ihres Stapels um [delta] Plätze (−1 = nach oben); offlinefähig über die Warteschlange. */
    suspend fun shiftCard(cardId: Long, delta: Int) {
        val card = dao.card(cardId) ?: return
        val list = dao.cardsInStack(card.stackId).toMutableList()
        val i = list.indexOfFirst { it.id == cardId }
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        list.forEachIndexed { idx, c -> if (c.position != idx) dao.setPosition(c.id, idx) }
        dao.insertOp(PendingOp(kind = KIND_MOVE, cardId = cardId, boardId = card.boardId, fromStackId = card.stackId, toStackId = card.stackId, position = j, setDone = null))
        runCatching { flushQueue() }
    }

    suspend fun createCard(boardId: Long, stackId: Long, title: String, dueEpochDay: Long? = null) {
        val created = api.createCard(boardId, stackId, title.trim())
        refresh()
        if (dueEpochDay != null) updateCard(created.id, title, "", dueEpochDay)
    }

    /** Nur online: legt die Spalte „Erledigt“ an. */
    suspend fun createDoneStack(boardId: Long) {
        val order = (dao.stacks(boardId).maxOfOrNull { it.position } ?: 0) + 1
        api.createStack(boardId, "Erledigt", order)
        refresh()
    }

    suspend fun boardDetail(boardId: Long): BoardDetailDto = api.board(boardId)

    /** Setzt oder entfernt ein Label auf dem Server und spiegelt es sofort in den Cache. */
    suspend fun setLabel(card: CardEntity, label: LabelDto, on: Boolean) {
        api.setLabel(card.boardId, card.stackId, card.id, label.id, on)
        val titles = card.labels.split('\u001f').filter { it.isNotBlank() }.toMutableList()
        if (on) { if (label.title !in titles) titles += label.title } else titles.remove(label.title)
        dao.setCardLabels(card.id, titles.joinToString("\u001f"))
    }

    suspend fun setAssignee(card: CardEntity, user: UserDto, on: Boolean) {
        api.setAssignee(card.boardId, card.stackId, card.id, user.uid, on)
        if (on) dao.insertAssignees(listOf(CardAssigneeEntity(card.id, user.uid, user.displayname ?: user.uid)))
        else dao.deleteAssignee(card.id, user.uid)
    }

    suspend fun attachments(card: CardEntity): List<AttachmentDto> = api.attachments(card.boardId, card.stackId, card.id)

    suspend fun downloadAttachment(card: CardEntity, attachment: AttachmentDto, target: java.io.File) = withContext(Dispatchers.IO) {
        target.outputStream().use { out ->
            api.downloadAttachment(card.boardId, card.stackId, card.id, attachment.id) { buffer, length -> out.write(buffer, 0, length) }
        }
    }

    suspend fun comments(cardId: Long): List<CommentDto> = api.comments(cardId)

    suspend fun addComment(cardId: Long, message: String) = api.addComment(cardId, message.trim())

    /**
     * Arbeitet die Warteschlange in Reihenfolge ab. Bei Netzfehler bleibt der Rest liegen; vom Server
     * abgelehnte Einträge (z. B. 403/404) werden verworfen. Gibt die Zahl verworfener Einträge zurück.
     */
    suspend fun flushQueue(): Int {
        var dropped = 0
        for (op in dao.ops()) {
            try {
                execute(op)
                dao.deleteOp(op.id)
            } catch (e: DeckApiException) {
                dao.deleteOp(op.id)
                dropped++
            } catch (e: IOException) {
                return dropped
            }
        }
        return dropped
    }

    private suspend fun execute(op: PendingOp) {
        val card = dao.card(op.cardId) ?: return
        if (op.kind == KIND_MOVE && (op.fromStackId != op.toStackId || op.setDone == null)) {
            api.reorderCard(op.boardId, op.fromStackId, op.cardId, op.toStackId, op.position)
        }
        // Beschreibung/Frist/Status hängen am Karten-PUT; Titel und Co. aus dem aktuellen lokalen Stand senden.
        val sendDone = supportsDoneField
        if (op.kind == KIND_UPDATE || (op.setDone != null && sendDone)) {
            val stackId = if (op.kind == KIND_MOVE) op.toStackId else card.stackId
            api.updateCard(
                op.boardId, stackId, card.id, card.title, card.description, card.ownerUid, card.position,
                dueIso(card.dueEpochDay), sendDone, if (card.done) nowIso() else null,
            )
        }
    }

    companion object {
        const val KIND_MOVE = "MOVE"
        const val KIND_UPDATE = "UPDATE"
        private const val KEY_DONE_FIELD = "server_has_done_field"
        private const val KEY_NC_LAST = "nc_last_notification_id"

        /** „2026-12-24T00:00:00+00:00“ → Epoch-Tag in lokaler Zeitzone; ungültig/leer → null. */
        fun parseDueDay(raw: String?, zone: ZoneId = ZoneId.systemDefault()): Long? {
            if (raw.isNullOrBlank()) return null
            return runCatching { OffsetDateTime.parse(raw).atZoneSameInstant(zone).toLocalDate().toEpochDay() }
                .recoverCatching { LocalDate.parse(raw.take(10)).toEpochDay() }
                .getOrNull()
        }

        /** Epoch-Tag → ISO-Zeitstempel (Mitternacht lokal) für den Server. */
        fun dueIso(epochDay: Long?, zone: ZoneId = ZoneId.systemDefault()): String? =
            epochDay?.let { LocalDate.ofEpochDay(it).atStartOfDay(zone).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME) }

        private fun nowIso(): String = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }
}
