package de.theo687.deck.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.TasksUi
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.DeckCard
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.GroupLabel
import de.theo687.deck.ui.common.HeaderMeta
import de.theo687.deck.ui.common.HeaderPill
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.Skeletons
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.common.initials
import de.theo687.deck.ui.boards.boardColor
import de.theo687.deck.ui.theme.DeckTheme
import java.time.LocalDate

@Composable
fun TasksScreen(
    ui: TasksUi,
    me: String,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onToggle: (String) -> Unit,
    onTick: (Long) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val c = DeckTheme.colors
    val open = ui.groups.filterKeys { it != TaskGroup.Done }.values.flatten()
    val late = ui.groups[TaskGroup.Overdue].orEmpty().size
    val today = LocalDate.now().toEpochDay()

    HeaderScaffold(
        title = "Meine Aufgaben",
        actions = { Avatar(initials(me), container = c.headInk.copy(alpha = 0.14f), content = c.headInk) },
        header = {
            HeaderMeta(R.drawable.ic_check_circle, "Offen: ${open.size} · aus ${open.map { it.boardTitle }.distinct().size} Boards")
            HeaderMeta(R.drawable.ic_calendar, "Überfällig: $late")
            var menu by rememberSaveable { mutableStateOf(false) }
            val names = ui.people.filter { it.uid in ui.selected }.map { if (it.uid == me) "Ich" else it.name }
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)) {
                HeaderPill(
                    when {
                        names.isEmpty() -> "Filter"
                        names.size == 1 -> "Filter · ${names[0]}"
                        else -> "Filter · ${names.size} Personen"
                    },
                    onClick = { menu = true }, selected = names.size > 1 || (names.size == 1 && names[0] != "Ich"),
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Text("Aufgaben anzeigen von", color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    ui.people.forEach { p ->
                        val on = p.uid in ui.selected
                        DropdownMenuItem(
                            text = { Text(if (p.uid == me) "Ich" else p.name, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal) },
                            leadingIcon = { Checkbox(checked = on, onCheckedChange = null) },
                            onClick = { onToggle(p.uid) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    Text("Nur Boards mit deinem Zugriff", color = c.ink2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
            }
        },
    ) {
        when {
            ui.groups.isEmpty() && loading -> Skeletons()
            ui.groups.isEmpty() && error != null -> StateBlock(R.drawable.ic_wifi, "Keine Verbindung", "Dein Server antwortet nicht. Deine zuletzt geladenen Aufgaben bleiben lesbar.", "Erneut versuchen" to onRetry)
            ui.groups.isEmpty() -> StateBlock(R.drawable.ic_check_circle, "Nichts zugewiesen", "Für die gewählten Personen gibt es in deinen Boards keine Aufgaben.")
            else -> RefreshBox(loading, onRetry) { LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp)) {
                if (open.isEmpty()) item("all-done") { StateBlock(R.drawable.ic_check_circle, "Alles erledigt") }
                var first = true
                ui.groups.forEach { (group, list) ->
                    item(key = "h-$group") {
                        GroupLabel(group.label, Modifier.padding(top = if (first) 0.dp else 0.dp), color = if (group == TaskGroup.Overdue) c.err else c.ink2)
                    }
                    first = false
                    items(list, key = { it.cardId }) { t ->
                        TaskRow(t, today, showPeople = ui.selected.size > 1, modifier = Modifier.animateItem(), onTick = { onTick(t.cardId) }, onOpen = { onOpen(t.cardId) })
                    }
                }
            } }
        }
    }
}

@Composable
private fun TaskRow(t: TaskItem, today: Long, showPeople: Boolean, modifier: Modifier, onTick: () -> Unit, onOpen: () -> Unit) {
    val c = DeckTheme.colors
    Row(modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.Top) {
        // Kreis zum Abhaken (44 dp Touch-Ziel, 26 dp sichtbar)
        Box(
            Modifier.padding(top = 8.dp).offset(x = (-8).dp).size(44.dp).clip(CircleShape).clickable(onClick = onTick)
                .semantics { contentDescription = if (t.done) "Wieder öffnen" else "Als erledigt markieren"; role = Role.Button },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(26.dp).clip(CircleShape)
                    .background(if (t.done) c.ok else androidx.compose.ui.graphics.Color.Transparent)
                    .border(2.dp, if (t.done) c.ok else c.ink2, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (t.done) DeckIcon(R.drawable.ic_check, tint = androidx.compose.ui.graphics.Color.White, size = 16.dp) }
        }
        DeckCard(Modifier.weight(1f), onClick = onOpen) {
            androidx.compose.foundation.layout.Column(Modifier.padding(16.dp)) {
                Text(
                    t.title, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null,
                    color = if (t.done) c.ink2 else MaterialTheme.colorScheme.onSurface,
                )
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(boardColor(t.boardColor, MaterialTheme.colorScheme.primary)))
                        Text(t.boardTitle, color = c.ink2, fontSize = 13.sp, maxLines = 1)
                    }
                    t.dueEpochDay?.let { d ->
                        val late = d < today && !t.done
                        val soon = d - today in 0..1 && !t.done
                        val tint = if (late) c.err else if (soon) c.warn else c.ink2
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DeckIcon(R.drawable.ic_calendar, tint = tint, size = 16.dp)
                            Text(if (late) "Überfällig · ${formatDay(d)}" else formatDay(d, today), color = tint, fontSize = 13.sp)
                        }
                    }
                    if (showPeople) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                            t.people.take(3).forEachIndexed { i, p -> Avatar(initials(p.name), small = true, modifier = Modifier.offset(x = (-6 * i).dp)) }
                        }
                    }
                }
            }
        }
    }
}
