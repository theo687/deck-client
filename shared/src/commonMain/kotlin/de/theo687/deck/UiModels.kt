package de.theo687.deck

import de.theo687.deck.ui.tasks.Person
import de.theo687.deck.ui.tasks.TaskGroup
import de.theo687.deck.ui.tasks.TaskItem

sealed interface LoginUi {
    data object Idle : LoginUi
    data class Waiting(val loginUrl: String) : LoginUi
    data class Failed(val message: String) : LoginUi
}

/** Nächste offene Karte eines Boards (frühste Frist zuerst) für die Stapel auf der Boards-Seite. */
data class NextCard(val title: String, val due: Long?)

data class TasksUi(
    val people: List<Person> = emptyList(),
    val selected: Set<String> = emptySet(),
    val groups: Map<TaskGroup, List<TaskItem>> = emptyMap(),
)
