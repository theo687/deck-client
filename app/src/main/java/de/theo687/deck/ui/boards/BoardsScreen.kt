package de.theo687.deck.ui.boards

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.ui.theme.DeckTheme

/** Board-Farbe der Deck-API (Hex ohne „#“); bei Fehler Akzentfarbe. */
private fun boardColor(hex: String?, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor("#" + hex!!.trimStart('#'))) }.getOrDefault(fallback)

@Composable
fun BoardsScreen(boards: List<BoardEntity>, onOpen: (BoardEntity) -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Boards", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onLogout) { Text("Abmelden") }
        }
        if (boards.isEmpty()) {
            Text("Noch keine Boards geladen.", color = DeckTheme.colors.ink2, modifier = Modifier.padding(top = 24.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(boards, key = { it.id }) { b ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surface).clickable { onOpen(b) }.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(boardColor(b.color, MaterialTheme.colorScheme.primary)))
                    Text(b.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 14.dp))
                }
            }
        }
    }
}
