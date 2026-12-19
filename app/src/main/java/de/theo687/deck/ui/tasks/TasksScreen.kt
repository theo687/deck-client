package de.theo687.deck.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.theo687.deck.TasksUi
import de.theo687.deck.ui.theme.DeckTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormat = DateTimeFormatter.ofPattern("d. MMM", Locale.GERMAN)

@Composable
fun TasksScreen(ui: TasksUi, me: String, onToggle: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Meine Aufgaben", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp))
        Text(
            "Aufgaben anzeigen von · nur Boards mit deinem Zugriff",
            style = MaterialTheme.typography.bodySmall,
            color = DeckTheme.colors.ink2,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp, end = 20.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)) {
            items(ui.people, key = { it.uid }) { p ->
                FilterChip(
                    selected = p.uid in ui.selected,
                    onClick = { onToggle(p.uid) },
                    label = { Text(if (p.uid == me) "Ich" else p.name) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        if (ui.groups.isEmpty()) {
            Text(
                "Nichts zugewiesen. Für die gewählten Personen gibt es in deinen Boards keine Aufgaben.",
                color = DeckTheme.colors.ink2,
                modifier = Modifier.padding(20.dp),
            )
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
            ui.groups.forEach { (group, list) ->
                item(key = "h-$group") {
                    Text(
                        group.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (group == TaskGroup.Overdue) DeckTheme.colors.err else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    )
                }
                items(list, key = { it.cardId }) { t -> TaskCard(t) }
            }
        }
    }
}

@Composable
private fun TaskCard(t: TaskItem) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface).padding(16.dp),
    ) {
        Text(t.title, style = MaterialTheme.typography.titleMedium)
        val due = t.dueEpochDay?.let { LocalDate.ofEpochDay(it).format(dayFormat) }
        val meta = listOfNotNull(t.boardTitle, t.stackTitle, due).joinToString(" · ")
        Text(meta, style = MaterialTheme.typography.bodySmall, color = DeckTheme.colors.ink2, modifier = Modifier.padding(top = 4.dp))
    }
}
