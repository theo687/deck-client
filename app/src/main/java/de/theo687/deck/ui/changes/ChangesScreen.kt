package de.theo687.deck.ui.changes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.local.ChangeEventEntity
import de.theo687.deck.ui.theme.DeckTheme
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Liste der erkannten Änderungen; beim Verlassen des Tabs gelten alle als gelesen. */
@Composable
fun ChangesScreen(events: List<ChangeEventEntity>, onOpenCard: (Long) -> Unit, onSeen: () -> Unit) {
    // Ungelesen-Markierung nur für den Zeitpunkt des Öffnens einfrieren.
    val unreadAtOpen = remember { events.filter { !it.isRead }.map { it.id }.toSet() }
    DisposableEffect(Unit) { onDispose { onSeen() } }
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.GERMANY) }

    Column(Modifier.fillMaxSize()) {
        Text("Änderungen", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp))
        if (events.isEmpty()) {
            Text(
                "Noch nichts Neues. Änderungen an deinen Karten erscheinen hier und als Benachrichtigung.",
                color = DeckTheme.colors.ink2,
                modifier = Modifier.padding(20.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            items(events, key = { it.id }) { e ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(enabled = e.cardId != null) { e.cardId?.let(onOpenCard) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        Modifier.padding(top = 7.dp, end = 12.dp).size(9.dp).clip(CircleShape)
                            .background(if (e.id in unreadAtOpen) MaterialTheme.colorScheme.primary else DeckTheme.colors.line),
                    )
                    Column {
                        Text(e.text, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${e.boardTitle} · ${fmt.format(Date(e.createdAt))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeckTheme.colors.ink2,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
