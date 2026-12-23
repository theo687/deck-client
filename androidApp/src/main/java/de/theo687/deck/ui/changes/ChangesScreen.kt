package de.theo687.deck.ui.changes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.data.local.ChangeEventEntity
import de.theo687.deck.data.sync.Kind
import de.theo687.deck.ui.common.BoardSquare
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.GroupLabel
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.MeButton
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.common.dealIn
import de.theo687.deck.ui.theme.DeckTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val dayFmt = DateTimeFormatter.ofPattern("d. MMMM", Locale.GERMAN)

private fun groupOf(createdAt: Long, today: LocalDate): String {
    val d = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (d) {
        today -> "Heute"
        today.minusDays(1) -> "Gestern"
        else -> d.format(dayFmt)
    }
}

/** „vor 12 Minuten“ innerhalb der letzten Stunde, sonst die Uhrzeit. */
private fun whenText(createdAt: Long, now: Long): String {
    val mins = (now - createdAt) / 60_000
    return if (mins in 0..59) (if (mins < 1) "gerade eben" else if (mins == 1L) "vor 1 Minute" else "vor $mins Minuten")
    else Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).format(timeFmt)
}

private fun iconFor(kind: String) = when (kind) {
    Kind.ASSIGNED, Kind.UNASSIGNED -> R.drawable.ic_user
    Kind.MOVED -> R.drawable.ic_arrow_right
    Kind.DONE -> R.drawable.ic_check
    Kind.DUE -> R.drawable.ic_calendar
    Kind.RENAMED -> R.drawable.ic_comment
    Kind.REMOVED -> R.drawable.ic_close
    else -> R.drawable.ic_bell
}

/** Änderungen: Ereignisse nach Tag gruppiert; Ungelesenes liegt auf einer Karte, „Alle gelesen“ steht in der ersten Gruppe. */
@Composable
fun ChangesScreen(
    events: List<ChangeEventEntity>,
    me: String,
    boardColors: Map<String, Color>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onOpenCard: (Long) -> Unit,
    onReadAll: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val today = LocalDate.now()
    val now = System.currentTimeMillis()
    val anyUnread = events.any { !it.isRead }
    HeaderScaffold(title = "Änderungen", actions = { MeButton(me, onOpenSettings) }) {
        if (events.isEmpty()) {
            StateBlock(R.drawable.ic_check_circle, "Alles im Blick", "Ändert jemand eine Karte oder weist dir etwas zu, steht es hier.")
        } else {
            RefreshBox(refreshing, onRefresh) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 36.dp)) {
                    var last = ""
                    var n = 0
                    events.forEach { e ->
                        val g = groupOf(e.createdAt, today)
                        if (g != last) {
                            val first = last.isEmpty()
                            last = g
                            item(key = "g-$g") {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                                    GroupLabel(g, first = first, modifier = Modifier.weight(1f))
                                    if (first && anyUnread) Text(
                                        "Alle gelesen", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.heightIn(min = 44.dp).clickable(onClick = onReadAll).padding(horizontal = 4.dp).padding(top = 12.dp),
                                    )
                                }
                            }
                        }
                        val i = n++
                        item(key = e.id) { EventRow(e, now, boardColors[e.boardTitle] ?: boardColor(null, e.boardTitle.hashCode()), Modifier.animateItem().dealIn(i), onOpenCard) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventRow(e: ChangeEventEntity, now: Long, color: Color, modifier: Modifier, onOpenCard: (Long) -> Unit) {
    val c = DeckTheme.colors
    Row(
        modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(18.dp))
            .background(if (e.isRead) Color.Transparent else MaterialTheme.colorScheme.surface)
            .clickable(enabled = e.cardId != null) { e.cardId?.let(onOpenCard) }.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(c.accentSoft), contentAlignment = Alignment.Center) {
            DeckIcon(iconFor(e.kind), tint = MaterialTheme.colorScheme.onSurface, size = 20.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(e.text, fontSize = 15.5.sp, lineHeight = 21.sp)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardSquare(color)
                Text("${e.boardTitle}, ${whenText(e.createdAt, now)}", color = c.ink2, fontSize = 13.sp)
            }
        }
    }
}
