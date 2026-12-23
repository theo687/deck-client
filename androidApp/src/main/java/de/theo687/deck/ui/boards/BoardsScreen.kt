package de.theo687.deck.ui.boards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.R
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.Avatar
import de.theo687.deck.ui.common.DeckCard
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.IconBtn
import de.theo687.deck.ui.common.Skeletons
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.theme.DeckTheme

/** Board-Farbe der Deck-API (Hex ohne „#“); bei Fehler Akzentfarbe. */
fun boardColor(hex: String?, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor("#" + hex!!.trimStart('#'))) }.getOrDefault(fallback)

@Composable
fun BoardsScreen(
    boards: List<BoardEntity>,
    openCounts: Map<Long, Int>,
    newCounts: Map<String, Int>,
    me: String,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpen: (BoardEntity) -> Unit,
) {
    val c = DeckTheme.colors
    HeaderScaffold(
        title = "Boards",
        actions = {
            IconBtn(R.drawable.ic_moon, "Darstellung wechseln", c.headInk, onToggleTheme)
            Avatar(de.theo687.deck.ui.common.initials(me), container = c.headInk.copy(alpha = 0.14f), content = c.headInk)
        },
    ) {
        when {
            boards.isEmpty() && loading -> Skeletons()
            boards.isEmpty() && error != null -> StateBlock(R.drawable.ic_wifi, "Keine Verbindung", "Dein Server antwortet nicht. Deine zuletzt geladenen Boards bleiben lesbar.", "Erneut versuchen" to onRetry)
            boards.isEmpty() -> StateBlock(R.drawable.ic_board, "Noch keine Boards", "Lege in Nextcloud Deck ein Board an. Es erscheint hier automatisch.")
            else -> RefreshBox(loading, onRetry) { LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp)) {
                item { Text("Tippe ein Board, um seine Karten zu sehen.", color = c.ink2, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp, bottom = 16.dp)) }
                items(boards, key = { it.id }) { b ->
                    val open = openCounts[b.id] ?: 0
                    val fresh = newCounts[b.title] ?: 0
                    DeckCard(Modifier.padding(bottom = 12.dp), onClick = { onOpen(b) }) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(boardColor(b.color, MaterialTheme.colorScheme.primary)))
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(b.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Text("$open offene Karten", color = c.ink2, fontSize = 13.sp)
                            }
                            if (fresh > 0) {
                                Text(
                                    "$fresh neu", color = c.accentInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 9.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            } }
        }
    }
}
