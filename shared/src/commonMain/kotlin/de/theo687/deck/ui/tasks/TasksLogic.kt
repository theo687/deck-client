package de.theo687.deck.ui.tasks

import de.theo687.deck.data.DueDay
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.TaskRow

data class Person(val uid: String, val name: String)

enum class TaskGroup(val label: String) {
    Overdue("Überfällig"),
    Today("Heute"),
    ThisWeek("Diese Woche"),
    NextWeek("Nächste Woche"),
    Later("Später"),
    NoDate("Ohne Datum"),
    Done("Erledigt"),
}

data class TaskItem(
    val cardId: Long,
    val title: String,
    val boardTitle: String,
    val boardColor: String?,
    val stackTitle: String,
    val dueEpochDay: Long?,
    val people: List<Person>,
    val done: Boolean,
    val group: TaskGroup,
    val boardId: Long = 0,
)

private val doneStackNames = setOf("erledigt", "done", "fertig")

fun isDoneStack(title: String) = title.trim().lowercase() in doneStackNames

/** Alle Personen, die in den Karten vorkommen (für die Filter-Chips), „ich“ zuerst. */
fun allPeople(assignees: List<CardAssigneeEntity>, meUid: String): List<Person> =
    assignees.map { Person(it.uid, it.displayName) }.distinctBy { it.uid }
        .sortedWith(compareBy({ it.uid != meUid }, { it.name.lowercase() }))

/**
 * Baut die Aufgabenliste: nur Karten, die mindestens einer der [selected] Personen zugewiesen sind,
 * gruppiert nach Frist relativ zu [today] (Epoch-Tag). Reihenfolge der Gruppen = Reihenfolge von [TaskGroup].
 */
fun buildTasks(
    rows: List<TaskRow>,
    assignees: List<CardAssigneeEntity>,
    selected: Set<String>,
    today: Long,
): Map<TaskGroup, List<TaskItem>> {
    val byCard = assignees.groupBy { it.cardId }
    // „Diese Woche“ reicht bis Sonntag, dann folgt „Nächste Woche“, alles danach ist „Später“.
    val daysToSunday = 7 - DueDay.weekday(today)
    val items = rows.mapNotNull { row ->
        val people = byCard[row.cardId].orEmpty().map { Person(it.uid, it.displayName) }
        if (people.none { it.uid in selected }) return@mapNotNull null
        val due = row.dueEpochDay
        val group = when {
            row.done || isDoneStack(row.stackTitle) -> TaskGroup.Done
            due == null -> TaskGroup.NoDate
            due < today -> TaskGroup.Overdue
            due == today -> TaskGroup.Today
            due - today <= daysToSunday -> TaskGroup.ThisWeek
            due - today <= daysToSunday + 7 -> TaskGroup.NextWeek
            else -> TaskGroup.Later
        }
        TaskItem(row.cardId, row.title, row.boardTitle, row.boardColor, row.stackTitle, due, people, group == TaskGroup.Done, group, row.boardId)
    }
    return TaskGroup.entries.associateWith { g -> items.filter { it.group == g } }.filterValues { it.isNotEmpty() }
}
