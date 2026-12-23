package de.theo687.deck.data.sync

import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.tasks.isDoneStack

/** Ein erkanntes Ereignis; [kind] steuert Symbol/Sortierung, [text] ist die fertige Meldung. */
data class NewEvent(val cardId: Long?, val boardTitle: String, val kind: String, val text: String)

/** Stand der lokalen Datenbank (alt) bzw. des Servers (neu). */
data class Snapshot(
    val boards: List<BoardEntity>,
    val stacks: List<StackEntity>,
    val cards: List<CardEntity>,
    val assignees: List<CardAssigneeEntity>,
)

object Kind {
    const val ASSIGNED = "ASSIGNED"
    const val UNASSIGNED = "UNASSIGNED"
    const val MOVED = "MOVED"
    const val DONE = "DONE"
    const val DUE = "DUE"
    const val RENAMED = "RENAMED"
    const val REMOVED = "REMOVED"
    const val NEXTCLOUD = "NEXTCLOUD"
}

/**
 * Die Deck-API liefert keinen Änderungs-Feed, daher vergleicht der Client den alten mit dem neuen Stand.
 * Berücksichtigt werden nur Karten, die [me] zugewiesen sind (vorher oder nachher). Eigene Änderungen
 * erscheinen nicht, weil sie vor dem Abgleich bereits lokal angewendet und gesendet wurden.
 */
fun diffSnapshots(old: Snapshot, new: Snapshot, me: String): List<NewEvent> {
    val oldCards = old.cards.associateBy { it.id }
    val newCards = new.cards.associateBy { it.id }
    val oldMine = old.assignees.filter { it.uid == me }.map { it.cardId }.toSet()
    val newMine = new.assignees.filter { it.uid == me }.map { it.cardId }.toSet()
    val oldStacks = old.stacks.associateBy { it.id }
    val newStacks = new.stacks.associateBy { it.id }
    val boardTitles = (old.boards + new.boards).associate { it.id to it.title }
    val events = mutableListOf<NewEvent>()

    fun ev(card: CardEntity, kind: String, text: String) =
        events.add(NewEvent(card.id, boardTitles[card.boardId].orEmpty(), kind, text))

    for (id in newMine + oldMine) {
        val o = oldCards[id]
        val n = newCards[id]
        val wasMine = id in oldMine
        val isMine = id in newMine
        when {
            n == null && o != null && wasMine -> ev(o, Kind.REMOVED, "„${o.title}“ wurde gelöscht oder archiviert")
            n != null && isMine && !wasMine -> ev(n, Kind.ASSIGNED, "Dir zugewiesen: „${n.title}“")
            n != null && !isMine && wasMine -> ev(n, Kind.UNASSIGNED, "Zuweisung entfernt: „${n.title}“")
            n != null && o != null && isMine && wasMine -> {
                if (n.stackId != o.stackId) {
                    val to = newStacks[n.stackId]?.title.orEmpty()
                    if (isDoneStack(to) || (n.done && !o.done)) ev(n, Kind.DONE, "Erledigt: „${n.title}“")
                    else ev(n, Kind.MOVED, "„${n.title}“ verschoben nach „$to“")
                } else if (n.done != o.done) {
                    ev(n, Kind.DONE, if (n.done) "Erledigt: „${n.title}“" else "Wieder geöffnet: „${n.title}“")
                }
                if (n.dueEpochDay != o.dueEpochDay) {
                    val due = n.dueEpochDay?.let { formatDay(it) } ?: "ohne Frist"
                    ev(n, Kind.DUE, "Frist geändert: „${n.title}“ → $due")
                }
                if (n.title != o.title) ev(n, Kind.RENAMED, "Umbenannt: „${o.title}“ → „${n.title}“")
            }
        }
    }
    return events
}
