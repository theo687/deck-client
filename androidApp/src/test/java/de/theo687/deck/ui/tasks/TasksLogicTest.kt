package de.theo687.deck.ui.tasks

import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.TaskRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasksLogicTest {
    // 20.000 ist ein Freitag: „Diese Woche“ reicht noch zwei Tage bis Sonntag.
    private val today = 20_000L
    private fun row(id: Long, due: Long?, stack: String = "Zu erledigen") =
        TaskRow(id, "Karte $id", due, 1, "Haushalt", null, stack, done = false)

    private val rows = listOf(
        row(1, today - 3), row(2, today), row(3, today + 2), row(4, today + 3),
        row(5, null), row(6, today - 1, "Erledigt"), row(7, today + 1),
        row(8, today + 9), row(10, today + 10),
    )
    private val assignees = listOf(
        CardAssigneeEntity(1, "theo", "Theo"), CardAssigneeEntity(2, "theo", "Theo"),
        CardAssigneeEntity(3, "theo", "Theo"), CardAssigneeEntity(4, "theo", "Theo"),
        CardAssigneeEntity(5, "theo", "Theo"), CardAssigneeEntity(6, "theo", "Theo"),
        CardAssigneeEntity(7, "lena", "Lena"),
        CardAssigneeEntity(8, "theo", "Theo"), CardAssigneeEntity(10, "theo", "Theo"),
    )

    @Test fun groupsByDueDateAndDoneStack() {
        val g = buildTasks(rows, assignees, setOf("theo"), today)
        assertEquals(listOf(1L), g[TaskGroup.Overdue]!!.map { it.cardId })
        assertEquals(listOf(2L), g[TaskGroup.Today]!!.map { it.cardId })
        assertEquals(listOf(3L), g[TaskGroup.ThisWeek]!!.map { it.cardId })
        // Sonntag ist today + 2, die nächste Woche endet also bei today + 9.
        assertEquals(listOf(4L, 8L), g[TaskGroup.NextWeek]!!.map { it.cardId })
        assertEquals(listOf(10L), g[TaskGroup.Later]!!.map { it.cardId })
        assertEquals(listOf(5L), g[TaskGroup.NoDate]!!.map { it.cardId })
        assertEquals(listOf(6L), g[TaskGroup.Done]!!.map { it.cardId })
    }

    @Test fun doneFlagAloneMovesCardToDoneGroup() {
        val r = listOf(TaskRow(1, "x", today - 5, 1, "B", null, "Zu erledigt", done = true))
        val g = buildTasks(r, listOf(CardAssigneeEntity(1, "theo", "Theo")), setOf("theo"), today)
        assertEquals(setOf(TaskGroup.Done), g.keys)
    }

    @Test fun personFilterHidesOthersAndCanBeExtended() {
        assertTrue(buildTasks(rows, assignees, setOf("theo"), today).values.flatten().none { it.cardId == 7L })
        val both = buildTasks(rows, assignees, setOf("theo", "lena"), today).values.flatten()
        assertTrue(both.any { it.cardId == 7L })
    }

    @Test fun unassignedCardsNeverAppear() {
        assertTrue(buildTasks(listOf(row(9, today)), emptyList(), setOf("theo"), today).isEmpty())
    }

    @Test fun peopleListPutsMeFirst() {
        val people = allPeople(assignees, "theo")
        assertEquals("theo", people.first().uid)
        assertEquals(listOf("theo", "lena"), people.map { it.uid })
    }
}
