package de.theo687.deck.data.sync

import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DifferTest {
    private val boards = listOf(BoardEntity(1, "Haushalt", null))
    private val stacks = listOf(StackEntity(10, 1, "Zu erledigen", 0), StackEntity(11, 1, "In Arbeit", 1), StackEntity(12, 1, "Erledigt", 2))

    private fun card(id: Long, stack: Long = 10, title: String = "Karte $id", due: Long? = null, done: Boolean = false) =
        CardEntity(id, 1, stack, title, "", "theo", due, 0, done)

    private fun snap(cards: List<CardEntity>, mine: Set<Long> = cards.map { it.id }.toSet(), others: Set<Long> = emptySet()) =
        Snapshot(boards, stacks, cards,
            mine.map { CardAssigneeEntity(it, "theo", "Theo") } + others.map { CardAssigneeEntity(it, "lena", "Lena") })

    @Test fun noChangeNoEvents() =
        assertTrue(diffSnapshots(snap(listOf(card(1))), snap(listOf(card(1))), "theo").isEmpty())

    @Test fun newAssignmentIsReported() {
        val old = snap(listOf(card(1)), mine = emptySet(), others = setOf(1))
        val new = snap(listOf(card(1)))
        assertEquals(listOf(Kind.ASSIGNED), diffSnapshots(old, new, "theo").map { it.kind })
    }

    @Test fun moveAndDoneAreDistinguished() {
        val moved = diffSnapshots(snap(listOf(card(1))), snap(listOf(card(1, stack = 11))), "theo")
        assertEquals(listOf(Kind.MOVED), moved.map { it.kind })
        assertTrue(moved.single().text.contains("In Arbeit"))
        val done = diffSnapshots(snap(listOf(card(1))), snap(listOf(card(1, stack = 12, done = true))), "theo")
        assertEquals(listOf(Kind.DONE), done.map { it.kind })
    }

    @Test fun dueChangeAndRename() {
        val ev = diffSnapshots(snap(listOf(card(1))), snap(listOf(card(1, title = "Neu", due = 20_000))), "theo")
        assertEquals(setOf(Kind.DUE, Kind.RENAMED), ev.map { it.kind }.toSet())
    }

    @Test fun deletedCardIsReported() =
        assertEquals(listOf(Kind.REMOVED), diffSnapshots(snap(listOf(card(1))), snap(emptyList()), "theo").map { it.kind })

    @Test fun otherPeoplesCardsAreIgnored() {
        val old = snap(listOf(card(2)), mine = emptySet(), others = setOf(2))
        val new = snap(listOf(card(2, stack = 12, done = true)), mine = emptySet(), others = setOf(2))
        assertTrue(diffSnapshots(old, new, "theo").isEmpty())
    }
}
