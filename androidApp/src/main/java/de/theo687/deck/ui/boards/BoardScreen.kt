package de.theo687.deck.ui.boards

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.data.local.CardAssigneeEntity
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.DeckCard
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.HeaderMeta
import de.theo687.deck.ui.common.HeaderPill
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.IconBtn
import de.theo687.deck.ui.common.LabelPill
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.Skeletons
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.common.initials
import de.theo687.deck.ui.theme.DeckTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Board wie im Entwurf: dunkle Kopfzeile mit Meta-Zeilen, „Filter“ und „Mitglieder“, Fortschrittsstriche für die Stapel,
 * darunter wischbare Seiten; rechts unten die Funktionsleiste (Suchen, Neue Karte, Nach oben).
 */
@Composable
fun BoardScreen(
    title: String,
    stacks: List<StackEntity>,
    cards: List<CardEntity>,
    assignees: List<CardAssigneeEntity>,
    me: String,
    loading: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onShift: (cardId: Long, delta: Int) -> Unit,
    onMove: (cardId: Long, stackId: Long) -> Unit,
    onOpenCard: (Long) -> Unit,
    onCreate: (stackId: Long, title: String) -> Unit,
) {
    val c = DeckTheme.colors
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState { stacks.size }
    var onlyMine by rememberSaveable { mutableStateOf(false) }
    var filterMenu by remember { mutableStateOf(false) }
    var members by remember { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var railOpen by rememberSaveable { mutableStateOf(false) }
    val lists = stacks.associate { it.id to rememberLazyListState() }

    val byCard = assignees.groupBy { it.cardId }
    val today = LocalDate.now().toEpochDay()
    val open = cards.filter { !it.done }
    val next = open.mapNotNull { it.dueEpochDay }.filter { it >= today }.minOrNull()
    val shown = cards.filter { card ->
        (!onlyMine || byCard[card.id].orEmpty().any { it.uid == me }) &&
            (query.isBlank() || card.title.contains(query, ignoreCase = true))
    }

    HeaderScaffold(
        title = title,
        navIcon = { IconBtn(R.drawable.ic_back, "Zurück", c.headInk, onBack) },
        header = {
            HeaderMeta(R.drawable.ic_clip, "Offene Karten: ${open.size}")
            HeaderMeta(R.drawable.ic_calendar, "Nächste Frist: ${next?.let { formatDay(it, today) } ?: "keine"}")
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    HeaderPill("Filter", { filterMenu = true }, selected = onlyMine)
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Nur meine Karten") },
                            leadingIcon = { Checkbox(checked = onlyMine, onCheckedChange = null) },
                            onClick = { onlyMine = !onlyMine; filterMenu = false },
                        )
                    }
                }
                HeaderPill("Mitglieder", { members = true })
            }
            // Stapel als Fortschrittsstriche mit Namen; Tippen springt zur Seite.
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stacks.forEachIndexed { i, s ->
                    val on = i == pager.currentPage
                    Column(
                        Modifier.weight(1f).heightIn(min = 44.dp).clickable { scope.launch { pager.animateScrollToPage(i) } },
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp).clip(RoundedCornerShape(9.dp)).background(if (on) MaterialTheme.colorScheme.primary else c.headInk.copy(alpha = 0.3f)))
                        Text(s.title, color = c.headInk.copy(alpha = if (on) 1f else 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, lineHeight = 14.sp, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        },
    ) {
        when {
            stacks.isEmpty() && loading -> Skeletons()
            stacks.isEmpty() -> StateBlock(R.drawable.ic_clip, "Hier ist es ruhig", "Dieses Board hat noch keine Stapel.")
            else -> Column(Modifier.fillMaxSize()) {
                AnimatedVisibility(searching) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it }, singleLine = true, label = { Text("Suchen in diesem Board") },
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    )
                }
                HorizontalPager(pager, modifier = Modifier.weight(1f)) { page ->
                    val stack = stacks[page]
                    val list = shown.filter { it.stackId == stack.id }
                    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                        Row(Modifier.padding(top = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stack.title, style = MaterialTheme.typography.headlineMedium)
                            Text("${list.size} Karten", color = c.ink2, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        if (list.isEmpty()) {
                            StateBlock(R.drawable.ic_clip, "Hier ist es ruhig", "Tippe auf das Plus, um die erste Karte anzulegen.")
                        }
                        RefreshBox(loading, onRefresh) { LazyColumn(Modifier.fillMaxSize(), state = lists.getValue(stack.id), contentPadding = PaddingValues(bottom = 140.dp)) {
                            items(list, key = { it.id }) { card ->
                                BoardCard(
                                    card, byCard[card.id].orEmpty(), today, Modifier.animateItem(), onOpen = { onOpenCard(card.id) },
                                    stacks = stacks, isFirst = card.id == list.firstOrNull()?.id, isLast = card.id == list.lastOrNull()?.id,
                                    onShift = { onShift(card.id, it) }, onMove = { onMove(card.id, it) },
                                )
                            }
                        } }
                    }
                }
            }
        }

        // Funktionsleiste rechts unten: Hauptknopf klappt Suchen, Neue Karte und Nach oben auf.
        if (stacks.isNotEmpty()) {
            Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 14.dp, bottom = 24.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedVisibility(railOpen) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RailItem("Suchen", R.drawable.ic_search) { searching = !searching; if (!searching) query = ""; railOpen = false }
                        RailItem("Neue Karte", R.drawable.ic_plus) { creating = true; railOpen = false }
                        RailItem("Nach oben", R.drawable.ic_up) {
                            railOpen = false
                            stacks.getOrNull(pager.currentPage)?.let { s -> scope.launch { lists.getValue(s.id).animateScrollToItem(0) } }
                        }
                    }
                }
                val angle by animateFloatAsState(if (railOpen) 45f else 0f, label = "rail")
                Box(
                    Modifier.size(60.dp).shadow(8.dp, CircleShape).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { railOpen = !railOpen },
                    contentAlignment = Alignment.Center,
                ) {
                    DeckIcon(R.drawable.ic_plus, tint = c.accentInk, size = 26.dp, modifier = Modifier.rotate(angle), description = "Funktionen öffnen")
                }
            }
        }
    }

    if (members) {
        val names = assignees.filter { a -> cards.any { it.id == a.cardId } }.map { it.displayName }.distinct().sorted()
        AlertDialog(
            onDismissRequest = { members = false },
            title = { Text("Mitglieder") },
            text = { Text(if (names.isEmpty()) "Auf diesem Board ist noch niemand zugewiesen." else names.joinToString("\n")) },
            confirmButton = { TextButton(onClick = { members = false }) { Text("OK") } },
        )
    }
    if (creating) {
        var text by rememberSaveable { mutableStateOf("") }
        val target = stacks.getOrNull(pager.currentPage)
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Neue Karte in „${target?.title.orEmpty()}“") },
            text = { OutlinedTextField(text, { text = it }, label = { Text("Titel") }, singleLine = true, shape = RoundedCornerShape(16.dp)) },
            confirmButton = { TextButton(enabled = text.isNotBlank() && target != null, onClick = { onCreate(target!!.id, text); creating = false }) { Text("Anlegen") } },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun RailItem(label: String, icon: Int, onClick: () -> Unit) {
    Row(Modifier.clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label, color = MaterialTheme.colorScheme.background, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.onBackground).padding(horizontal = 14.dp, vertical = 9.dp),
        )
        Box(Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onBackground), contentAlignment = Alignment.Center) {
            DeckIcon(icon, tint = MaterialTheme.colorScheme.background)
        }
    }
}

/** Karte im Stapel: Titel, darunter Frist, Kommentare, Labels und überlappende Avatare. */
@Composable
private fun BoardCard(
    card: CardEntity, people: List<CardAssigneeEntity>, today: Long, modifier: Modifier, onOpen: () -> Unit,
    stacks: List<StackEntity>, isFirst: Boolean, isLast: Boolean, onShift: (Int) -> Unit, onMove: (Long) -> Unit,
) {
    val c = DeckTheme.colors
    var menu by rememberSaveable(card.id) { mutableStateOf(false) }
    DeckCard(modifier.padding(bottom = 12.dp), onClick = onOpen, onLongClick = { menu = true }) {
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Nach oben") }, enabled = !isFirst, onClick = { menu = false; onShift(-1) }, modifier = Modifier.heightIn(min = 48.dp))
            DropdownMenuItem(text = { Text("Nach unten") }, enabled = !isLast, onClick = { menu = false; onShift(1) }, modifier = Modifier.heightIn(min = 48.dp))
            HorizontalDivider(color = c.line)
            Text("Verschieben nach", color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            stacks.filter { it.id != card.stackId }.forEach { s ->
                DropdownMenuItem(text = { Text(s.title) }, onClick = { menu = false; onMove(s.id) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    card.title, fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp, modifier = Modifier.weight(1f),
                    textDecoration = if (card.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    color = if (card.done) c.ink2 else MaterialTheme.colorScheme.onSurface,
                )
            }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                card.dueEpochDay?.let { d ->
                    val late = d < today && !card.done
                    val soon = d - today in 0..1 && !card.done
                    val tint = if (late) c.err else if (soon) c.warn else c.ink2
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DeckIcon(R.drawable.ic_calendar, tint = tint, size = 16.dp)
                        Text(if (late) "Überfällig · ${formatDay(d)}" else formatDay(d, today), color = tint, fontSize = 13.sp)
                    }
                }
                if (card.commentsCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DeckIcon(R.drawable.ic_comment, tint = c.ink2, size = 16.dp)
                        Text("${card.commentsCount}", color = c.ink2, fontSize = 13.sp)
                    }
                }
                checklistProgress(card.description)?.let { pr ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DeckIcon(R.drawable.ic_check_circle, tint = if (pr.done == pr.total) MaterialTheme.colorScheme.primary else c.ink2, size = 16.dp)
                        Text("${pr.done}/${pr.total}", color = c.ink2, fontSize = 13.sp)
                    }
                }
                card.labels.split('\u001f').filter { it.isNotBlank() }.take(2).forEach { LabelPill(it) }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    people.take(3).forEachIndexed { i, p -> Avatar(initials(p.displayName), small = true, modifier = Modifier.offset(x = (-6 * i).dp)) }
                }
            }
        }
    }
}
