package de.theo687.deck.ui.boards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.data.remote.AttachmentDto
import de.theo687.deck.data.remote.BoardDetailDto
import de.theo687.deck.data.remote.CommentDto
import de.theo687.deck.data.remote.LabelDto
import de.theo687.deck.data.remote.UserDto
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.IconBtn
import de.theo687.deck.ui.common.LabelPill
import de.theo687.deck.ui.common.PrimaryButton
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.common.initials
import de.theo687.deck.ui.theme.DeckTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Kartendetail als Sheet (Inhalt des unteren Blatts): Serifen-Titel, Zeilen mit Trennlinie (Stapel, Fällig, Zuständig, Labels),
 * Beschreibung, Kommentare und unten der große Button „Als erledigt markieren“ / „Wieder öffnen“.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailContent(
    card: CardEntity,
    stacks: List<StackEntity>,
    people: List<CardAssigneeEntity>,
    comments: List<CommentDto>,
    boardDetail: BoardDetailDto?,
    attachments: List<AttachmentDto>,
    onOpenAttachment: (AttachmentDto) -> Unit,
    onToggleLabel: (LabelDto, Boolean) -> Unit,
    onToggleAssignee: (UserDto, Boolean) -> Unit,
    onClose: () -> Unit,
    onSave: (title: String, description: String, dueEpochDay: Long?) -> Unit,
    onMove: (stackId: Long) -> Unit,
    onTick: () -> Unit,
    onComment: (String) -> Unit,
) {
    val c = DeckTheme.colors
    var title by rememberSaveable(card.id) { mutableStateOf(card.title) }
    var description by rememberSaveable(card.id) { mutableStateOf(card.description) }
    var due by rememberSaveable(card.id) { mutableStateOf(card.dueEpochDay) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var comment by rememberSaveable { mutableStateOf("") }
    var newItem by rememberSaveable { mutableStateOf("") }
    val dirty = title != card.title || description != card.description || due != card.dueEpochDay
    val today = LocalDate.now().toEpochDay()

    Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 12.dp), horizontalArrangement = Arrangement.End) {
            IconBtn(R.drawable.ic_close, "Schließen", c.ink2, onClose)
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            BasicTextField(
                value = title, onValueChange = { title = it },
                textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onBackground),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp),
            )

            DetailRow("Stapel") {
                Text(stacks.firstOrNull { it.id == card.stackId }?.title.orEmpty(), fontSize = 15.sp)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        "Verschieben", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.ink2,
                        modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(99.dp)).background(c.sunk).clickable { menu = true }.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        stacks.forEach { s -> DropdownMenuItem(text = { Text(s.title) }, onClick = { menu = false; onMove(s.id) }) }
                    }
                }
            }
            DetailRow("Fällig") {
                val d = due
                val late = d != null && d < today && !card.done
                val soon = d != null && d - today in 0..1 && !card.done
                Text(
                    d?.let { if (late) "Überfällig · ${formatDay(it)}" else formatDay(it, today) } ?: "Kein Datum",
                    color = if (late) c.err else if (soon) c.warn else MaterialTheme.colorScheme.onBackground, fontSize = 15.sp,
                    modifier = Modifier.heightIn(min = 44.dp).clickable { pickDate = true }.padding(vertical = 12.dp),
                )
                if (d != null) Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { TextButton(onClick = { due = null }) { Text("Entfernen") } }
            }
            DetailRow("Zuständig") {
                if (people.isEmpty()) Text("Niemand", color = c.ink2, fontSize = 15.sp)
                else Row(Modifier.padding(start = 6.dp)) { people.forEachIndexed { i, p -> Avatar(initials(p.displayName), small = true, modifier = Modifier.offset(x = (-6 * i).dp)) } }
                var open by rememberSaveable { mutableStateOf(false) }
                ChangePill(enabled = boardDetail != null, onClick = { open = true }) {
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        val members = boardDetail?.members.orEmpty()
                        if (members.isEmpty()) Text("Keine Mitglieder gefunden", color = c.ink2, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                        members.forEach { u ->
                            val on = people.any { it.uid == u.uid }
                            DropdownMenuItem(
                                text = { Text(u.displayname ?: u.uid) },
                                leadingIcon = { Checkbox(checked = on, onCheckedChange = null) },
                                onClick = { onToggleAssignee(u, !on) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
            DetailRow("Labels") {
                val labels = card.labels.split('\u001f').filter { it.isNotBlank() }
                if (labels.isEmpty()) Text("Keine", color = c.ink2, fontSize = 15.sp)
                else Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(6.dp)) { labels.forEach { LabelPill(it) } }
                var open by rememberSaveable { mutableStateOf(false) }
                ChangePill(enabled = boardDetail != null, onClick = { open = true }) {
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        val all = boardDetail?.labels.orEmpty()
                        if (all.isEmpty()) Text("Dieses Board hat keine Labels", color = c.ink2, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                        all.forEach { l ->
                            val on = l.title in labels
                            DropdownMenuItem(
                                text = { Text(l.title) },
                                leadingIcon = { Checkbox(checked = on, onCheckedChange = null) },
                                onClick = { onToggleLabel(l, !on) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = c.line)
            val items = parseChecklist(description)
            val progress = checklistProgress(description)
            Text(
                if (progress != null) "Aufgaben · ${progress.done} von ${progress.total}" else "Aufgaben",
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            )
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress.fraction }, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(99.dp)),
                    color = MaterialTheme.colorScheme.primary, trackColor = c.sunk,
                )
            }
            items.forEach { it0 ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = it0.checked, onCheckedChange = {
                        description = toggleChecklistLine(description, it0.lineIndex)
                        onSave(title.ifBlank { card.title }, description, due)
                    })
                    Text(
                        it0.text, modifier = Modifier.weight(1f), fontSize = 15.sp,
                        textDecoration = if (it0.checked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                        color = if (it0.checked) c.ink2 else MaterialTheme.colorScheme.onBackground,
                    )
                    IconBtn(R.drawable.ic_close, "Punkt entfernen", c.ink2, onClick = {
                        description = removeChecklistLine(description, it0.lineIndex)
                        onSave(title.ifBlank { card.title }, description, due)
                    })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(newItem, { newItem = it }, placeholder = { Text("Punkt hinzufügen …") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                TextButton(enabled = newItem.isNotBlank(), onClick = {
                    description = appendChecklistItem(description, newItem); newItem = ""
                    onSave(title.ifBlank { card.title }, description, due)
                }) { Text("Hinzufügen") }
            }
            Text("Beschreibung", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
            OutlinedTextField(description, { description = it }, placeholder = { Text("Beschreibung (Markdown)") }, minLines = 3, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())

            if (attachments.isNotEmpty()) {
                Text("Anhänge", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))
                attachments.forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable { onOpenAttachment(a) },
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DeckIcon(R.drawable.ic_clip, tint = c.ink2)
                        Text(a.data, modifier = Modifier.weight(1f), fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        a.extendedData?.filesize?.takeIf { it > 0 }?.let { Text(formatSize(it), color = c.ink2, fontSize = 13.sp) }
                    }
                }
            }

            Text("Kommentare", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp))
            if (comments.isEmpty()) Text("Noch keine Kommentare.", color = c.ink2, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            comments.forEach { m ->
                Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text(m.actorDisplayName ?: m.actorId.orEmpty(), color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 2.dp))
                    Text(m.message, fontSize = 14.5.sp, lineHeight = 21.sp)
                }
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(comment, { comment = it }, placeholder = { Text("Kommentar schreiben …") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                TextButton(enabled = comment.isNotBlank(), onClick = { onComment(comment); comment = "" }) { Text("Senden") }
            }
            if (dirty && title.isNotBlank()) {
                PrimaryButton("Änderungen speichern", onClick = { onSave(title, description, due) }, modifier = Modifier.padding(top = 16.dp))
            }
            PrimaryButton(
                if (card.done) "Wieder öffnen" else "Als erledigt markieren",
                onClick = onTick, modifier = Modifier.padding(top = 16.dp, bottom = 24.dp),
            )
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

/** Rechtsbündige „Ändern“-Pille; [menu] wird im selben Box-Anker gezeichnet. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ChangePill(enabled: Boolean, onClick: () -> Unit, menu: @Composable () -> Unit) {
    val c = DeckTheme.colors
    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
        Text(
            "Ändern", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (enabled) c.ink2 else c.ink2.copy(alpha = 0.4f),
            modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(99.dp)).background(c.sunk).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        )
        menu()
    }
}

/** Zeile mit Trennlinie oben, fester Schlüsselspalte (92 dp) und Wert – wie `.row` im Entwurf. */
@Composable
private fun DetailRow(key: String, value: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    HorizontalDivider(color = DeckTheme.colors.line)
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(key, color = DeckTheme.colors.ink2, fontSize = 15.sp, modifier = Modifier.width(92.dp))
        value()
    }
}


private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576.0)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
