package de.theo687.deck.ui.boards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.data.remote.CommentDto
import de.theo687.deck.ui.common.BackHeader
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.theme.DeckTheme
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    card: CardEntity,
    stacks: List<StackEntity>,
    comments: List<CommentDto>,
    onBack: () -> Unit,
    onSave: (title: String, description: String, dueEpochDay: Long?) -> Unit,
    onMove: (stackId: Long) -> Unit,
    onTick: () -> Unit,
    onComment: (String) -> Unit,
) {
    var title by rememberSaveable(card.id) { mutableStateOf(card.title) }
    var description by rememberSaveable(card.id) { mutableStateOf(card.description) }
    var due by rememberSaveable(card.id) { mutableStateOf(card.dueEpochDay) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var comment by rememberSaveable { mutableStateOf("") }
    val dirty = title != card.title || description != card.description || due != card.dueEpochDay

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        BackHeader("Karte", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = card.done, onCheckedChange = { onTick() })
                Text(if (card.done) "Erledigt" else "Offen", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(title, { title = it }, label = { Text("Titel") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it }, label = { Text("Beschreibung (Markdown)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickDate = true }) { Text(due?.let { "Frist: ${formatDay(it)}" } ?: "Frist setzen") }
                if (due != null) TextButton(onClick = { due = null }) { Text("Entfernen") }
            }
            val current = stacks.firstOrNull { it.id == card.stackId }
            Column {
                OutlinedButton(onClick = { menu = true }) { Text("Stapel: ${current?.title.orEmpty()}") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    stacks.forEach { s -> DropdownMenuItem(text = { Text(s.title) }, onClick = { menu = false; onMove(s.id) }) }
                }
            }
            Button(enabled = dirty && title.isNotBlank(), onClick = { onSave(title, description, due) }, modifier = Modifier.fillMaxWidth()) { Text("Speichern") }

            HorizontalDivider()
            Text("Kommentare", style = MaterialTheme.typography.titleLarge)
            if (comments.isEmpty()) Text("Noch keine Kommentare.", color = DeckTheme.colors.ink2)
            comments.forEach { c ->
                Column {
                    Text(c.actorDisplayName ?: c.actorId.orEmpty(), style = MaterialTheme.typography.labelLarge)
                    Text(c.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedTextField(comment, { comment = it }, label = { Text("Kommentar schreiben") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = comment.isNotBlank(), onClick = { onComment(comment); comment = "" }, modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) { Text("Senden") }
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = due?.let { it * 86_400_000L })
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay() }
                    pickDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Abbrechen") } },
        ) { DatePicker(state) }
    }
}
