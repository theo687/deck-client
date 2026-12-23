package de.theo687.deck.ui.tasks

import de.theo687.deck.resources.ic_wifi
import de.theo687.deck.resources.ic_check_circle
import de.theo687.deck.resources.ic_check
import de.theo687.deck.resources.Res
import de.theo687.deck.data.DueDay
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.TasksUi
import de.theo687.deck.ui.boards.CardFace
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.GroupLabel
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.MeButton
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.Skeletons
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.common.dayOfMonth
import de.theo687.deck.ui.common.dealIn
import de.theo687.deck.ui.common.relDay
import de.theo687.deck.ui.common.weekStart
import de.theo687.deck.ui.common.weekdayShort
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.Fraunces
import kotlinx.coroutines.launch

/**
 * Aufgaben: die Woche als Streifen (Farbstriche je Board), Personenfilter als Chips und die Karten nach Frist
 * gruppiert, mit Kalenderblatt. Abhaken per Kreis rechts oder per Wisch nach rechts.
 */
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
    onOpenSettings: () -> Unit,
) {
    val c = DeckTheme.colors
    val today = DueDay.today()
    var day by rememberSaveable { mutableStateOf<Long?>(null) }
    val open = ui.groups.filterKeys { it != TaskGroup.Done }.values.flatten()
    val week = weekStart(today)

    HeaderScaffold(
        title = "Aufgaben",
        actions = { MeButton(me, onOpenSettings) },
        header = {
            // Wochenstreifen: nach links wischen zeigt die nächste Woche.
            val pager = rememberPagerState { 2 }
            HorizontalPager(pager, Modifier.fillMaxWidth().padding(bottom = 12.dp)) { page ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0L..6L).forEach { i ->
                        val d = week + page * 7 + i
                        val list = open.filter { it.dueEpochDay == d }
                        WeekDay(d, d == today, day == d, list.take(3).map { boardColor(it.boardColor, it.boardId.toInt()) }, list.size, Modifier.weight(1f)) {
                            day = if (day == d) null else d
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ui.people.forEach { p ->
                    PersonChip(if (p.uid == me) "Ich" else p.name, p.name, p.uid in ui.selected) { onToggle(p.uid) }
                }
            }
        },
    ) {
        val listPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 36.dp)
        when {
            ui.groups.isEmpty() && loading -> Skeletons()
            ui.groups.isEmpty() && error != null -> StateBlock(Res.drawable.ic_wifi, "Keine Verbindung", "Dein Server antwortet nicht. Zuletzt geladene Aufgaben bleiben lesbar.", "Erneut versuchen" to onRetry)
            ui.groups.isEmpty() -> StateBlock(Res.drawable.ic_check_circle, "Nichts zugewiesen", "Sobald dir jemand eine Karte zuweist, erscheint sie hier, egal in welchem Board.")
            else -> RefreshBox(loading, onRetry) {
                val showPeople = ui.selected.size > 1
                val picked = day
                LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding) {
                    if (picked != null) {
                        val list = open.filter { it.dueEpochDay == picked }
                        item("day") { GroupLabel(relDay(picked, today).replaceFirstChar { it.uppercase() }, first = true) }
                        if (list.isEmpty()) item("none") { StateBlock(Res.drawable.ic_check_circle, "Nichts fällig", "Tippe den Tag noch einmal an, um alle Aufgaben zu sehen.") }
                        itemsIndexed(list, key = { _, t -> "d-${t.cardId}" }) { n, t -> TaskRow(t, today, showPeople, Modifier.animateItem().dealIn(n), { onTick(t.cardId) }, { onOpen(t.cardId) }) }
                    } else {
                        if (open.isEmpty()) item("all-done") { StateBlock(Res.drawable.ic_check_circle, "Alles erledigt", "Neue Aufgaben erscheinen hier von selbst.") }
                        var first = true
                        var n = 0
                        ui.groups.forEach { (group, list) ->
                            val isFirst = first
                            item(key = "h-$group") { GroupLabel(group.label, count = list.size, first = isFirst, color = if (group == TaskGroup.Overdue) c.err else MaterialTheme.colorScheme.onBackground) }
                            first = false
                            itemsIndexed(list, key = { _, t -> t.cardId }) { i, t ->
                                TaskRow(t, today, showPeople, Modifier.animateItem().dealIn(n + i), { onTick(t.cardId) }, { onOpen(t.cardId) })
                            }
                            n += list.size
                        }
                        item("note") { Text("Nur Karten aus Boards, auf die du Zugriff hast.", color = c.ink2, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(top = 20.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDay(day: Long, isToday: Boolean, selected: Boolean, colors: List<Color>, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = DeckTheme.colors
    val ink = if (selected) c.head else c.headInk
    Column(
        modifier.heightIn(min = 78.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.headInk else if (isToday) c.headInk.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick).padding(top = 8.dp, bottom = 7.dp)
            .semantics { this.selected = selected; contentDescription = "${weekdayShort(day)} ${dayOfMonth(day)}., $count fällig" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(weekdayShort(day), color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.alpha(0.75f))
        Text(dayOfMonth(day).toString(), color = ink, fontFamily = Fraunces, fontSize = 23.sp, fontWeight = FontWeight.Medium, lineHeight = 26.sp)
        Column(Modifier.width(20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            colors.forEach { Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(it)) }
        }
    }
}

@Composable
private fun PersonChip(label: String, fullName: String, selected: Boolean, onClick: () -> Unit) {
    val c = DeckTheme.colors
    val ink = if (selected) c.head else c.headInk
    val shape = RoundedCornerShape(99.dp)
    Row(
        Modifier.heightIn(min = 44.dp).clip(shape).background(if (selected) c.headInk else Color.Transparent)
            .border(1.5.dp, c.headInk.copy(alpha = 0.32f), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 6.dp, end = 15.dp)
            .semantics { this.selected = selected; contentDescription = "Aufgaben von $label" },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Avatar(de.theo687.deck.ui.common.initials(fullName), container = ink.copy(alpha = 0.16f), content = ink, size = 32.dp)
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Aufgabenzeile: Karte mit Kalenderblatt, Abhak-Kreis rechts; Wisch nach rechts erledigt sie. */
@Composable
private fun TaskRow(t: TaskItem, today: Long, showPeople: Boolean, modifier: Modifier, onTick: () -> Unit, onOpen: () -> Unit) {
    val c = DeckTheme.colors
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val offset = remember { Animatable(0f) }
    val threshold = with(density) { 110.dp.toPx() }
    val color = boardColor(t.boardColor, t.boardId.toInt())
    Box(modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        // Darunter liegt die grüne Fläche „Erledigt“, die beim Wischen sichtbar wird.
        Row(
            Modifier.matchParentSize().clip(RoundedCornerShape(18.dp)).background(c.ok.copy(alpha = (offset.value / (threshold * 0.8f)).coerceIn(0f, 1f))).padding(start = 20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (offset.value > 8f) {
                DeckIcon(Res.drawable.ic_check, tint = MaterialTheme.colorScheme.background, size = 22.dp)
                Text(if (t.done) "Wieder öffnen" else "Erledigt", color = MaterialTheme.colorScheme.background, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            Modifier.graphicsLayer { translationX = offset.value; rotationZ = offset.value / density.density / 90f * 1f }
                .pointerInput(t.cardId, t.done) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offset.value > threshold) { offset.animateTo(size.width.toFloat(), androidx.compose.animation.core.tween(180)); onTick(); offset.snapTo(0f) }
                                else offset.animateTo(0f)
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                        onHorizontalDrag = { change, amount -> change.consume(); scope.launch { offset.snapTo((offset.value + amount).coerceAtLeast(0f)) } },
                    )
                },
        ) {
            CardFace(
                title = t.title, due = t.dueEpochDay, done = t.done, today = today, boardColor = color, boardName = t.boardTitle,
                people = if (showPeople) t.people.map { it.name } else emptyList(), endPadding = 48.dp, onClick = onOpen,
            )
            Box(
                Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(48.dp).clip(CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onTick)
                    .semantics { contentDescription = "${t.title} ${if (t.done) "wieder öffnen" else "als erledigt markieren"}" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape).background(if (t.done) c.ok else Color.Transparent)
                        .border(2.dp, if (t.done) c.ok else c.ink2, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (t.done) DeckIcon(Res.drawable.ic_check, tint = MaterialTheme.colorScheme.background, size = 18.dp) }
            }
        }
    }
}
