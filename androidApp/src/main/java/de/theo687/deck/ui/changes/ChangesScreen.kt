package de.theo687.deck.ui.changes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.data.local.ChangeEventEntity
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.GroupLabel
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.IconBtn
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.StateBlock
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

/** „vor 12 Min.“ innerhalb der letzten Stunde, sonst die Uhrzeit. */
private fun whenText(createdAt: Long, now: Long): String {
    val mins = (now - createdAt) / 60_000
    return if (mins in 0..59) (if (mins < 1) "gerade eben" else "vor $mins Min.")
    else Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).format(timeFmt)
}

@Composable
fun ChangesScreen(events: List<ChangeEventEntity>, refreshing: Boolean, onRefresh: () -> Unit, onOpenCard: (Long) -> Unit, onReadAll: () -> Unit) {
    val c = DeckTheme.colors
    val today = LocalDate.now()
    val now = System.currentTimeMillis()
    HeaderScaffold(
        title = "Änderungen",
        actions = { IconBtn(R.drawable.ic_read_all, "Alle als gelesen markieren", c.headInk, onReadAll) },
    ) {
        if (events.isEmpty()) {
            StateBlock(R.drawable.ic_bell, "Alles im Blick", "Sobald jemand eine Karte ändert oder dir etwas zuweist, steht es hier.")
        } else {
            RefreshBox(refreshing, onRefresh) { LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 24.dp)) {
                var last = ""
                events.forEach { e ->
                    val g = groupOf(e.createdAt, today)
                    if (g != last) {
                        last = g
                        item(key = "g-$g") { GroupLabel(g, Modifier.padding(top = 4.dp)) }
                    }
                    item(key = e.id) { EventRow(e, now, onOpenCard) }
                }
            } }
        }
    }
}

@Composable
private fun EventRow(e: ChangeEventEntity, now: Long, onOpenCard: (Long) -> Unit) {
    val c = DeckTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp))
            .clickable(enabled = e.cardId != null) { e.cardId?.let(onOpenCard) }.padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.padding(top = 8.dp).size(9.dp).clip(CircleShape).background(if (e.isRead) Color.Transparent else MaterialTheme.colorScheme.primary))
        Box(Modifier.padding(start = 12.dp).size(36.dp).clip(CircleShape).background(c.accentSoft), contentAlignment = Alignment.Center) {
            DeckIcon(R.drawable.ic_bell, tint = MaterialTheme.colorScheme.primary, size = 18.dp)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(e.text, fontSize = 15.sp, lineHeight = 21.sp)
            Text("${e.boardTitle} · ${whenText(e.createdAt, now)}", color = c.ink2, fontSize = 12.5.sp)
        }
    }
}
