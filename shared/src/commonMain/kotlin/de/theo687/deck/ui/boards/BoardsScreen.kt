package de.theo687.deck.ui.boards

import de.theo687.deck.resources.ic_wifi
import de.theo687.deck.resources.ic_board
import de.theo687.deck.resources.ic_arrow_right
import de.theo687.deck.resources.Res
import de.theo687.deck.data.DueDay
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.NextCard
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.HeaderScaffold
import de.theo687.deck.ui.common.MeButton
import de.theo687.deck.ui.common.RefreshBox
import de.theo687.deck.ui.common.Skeletons
import de.theo687.deck.ui.common.StateBlock
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.common.dealIn
import de.theo687.deck.ui.common.errOnHead
import de.theo687.deck.ui.common.relDay
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.Fraunces
import de.theo687.deck.ui.theme.OnPastel

/** Was bei mir fällig ist: Zeile unter dem Titel („2 überfällig, 1 heute fällig“). */
data class DueSummary(val overdue: Int = 0, val today: Int = 0, val tomorrow: Int = 0)

private val EDGE_BASE = Color(0xFF121213)

/**
 * Boards als Kartenstapel: Jede Kante unter einem Board ist eine offene Karte, die Dicke zeigt also die Arbeit.
 * Farbe gehört allein den Boards, die Oberfläche bleibt neutral.
 */
@Composable
fun BoardsScreen(
    boards: List<BoardEntity>,
    openCounts: Map<Long, Int>,
    nextCards: Map<Long, NextCard>,
    newCounts: Map<String, Int>,
    due: DueSummary,
    me: String,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTasks: () -> Unit,
    onCustomize: (BoardEntity) -> Unit,
    onOpen: (BoardEntity, androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val c = DeckTheme.colors
    val today = DueDay.today()
    HeaderScaffold(
        title = "Boards",
        actions = { MeButton(me, onOpenSettings) },
        header = {
            if (boards.isNotEmpty()) Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onOpenTasks).padding(start = 20.dp, end = 20.dp).offset(y = (-6).dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(dueText(due, errOnHead(c.head)), color = c.headInk, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                DeckIcon(Res.drawable.ic_arrow_right, tint = c.headInk, size = 20.dp)
            }
        },
    ) {
        when {
            boards.isEmpty() && loading -> Skeletons()
            boards.isEmpty() && error != null -> StateBlock(Res.drawable.ic_wifi, "Keine Verbindung", "Dein Server antwortet nicht. Zuletzt geladene Boards bleiben lesbar.", "Erneut versuchen" to onRetry)
            boards.isEmpty() -> StateBlock(Res.drawable.ic_board, "Noch keine Boards", "Lege in Nextcloud Deck ein Board an. Es erscheint hier automatisch.")
            else -> RefreshBox(loading, onRetry) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 36.dp)) {
                    itemsIndexed(boards, key = { _, b -> b.id }) { i, b ->
                        val open = openCounts[b.id] ?: 0
                        BoardDeck(
                            b, i, open, nextCards[b.id], newCounts[b.title] ?: 0, today,
                            Modifier.dealIn(i).animateItem(), onClick = { r -> onOpen(b, r) }, onLongClick = { onCustomize(b) },
                        )
                    }
                    item("hint") {
                        Text("Lange drücken ändert Farbe und Reihenfolge.", color = c.ink2, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

private fun dueText(d: DueSummary, errColor: Color): AnnotatedString = buildAnnotatedString {
    val parts = mutableListOf<AnnotatedString>()
    if (d.overdue > 0) parts += buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = errColor)) { append("${d.overdue} überfällig") } }
    if (d.today > 0) parts += AnnotatedString("${d.today} heute fällig")
    if (d.tomorrow > 0) parts += AnnotatedString("${d.tomorrow} morgen fällig")
    if (parts.isEmpty()) append("Nichts Dringendes bei dir")
    parts.forEachIndexed { i, p -> if (i > 0) append(", "); append(p) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoardDeck(
    board: BoardEntity, index: Int, open: Int, next: NextCard?, fresh: Int, today: Long,
    modifier: Modifier, onClick: (androidx.compose.ui.geometry.Rect) -> Unit, onLongClick: () -> Unit,
) {
    val color = boardColor(board.color, index)
    val n = open.coerceAtMost(14)
    val edge = lerp(color, EDGE_BASE, 0.42f)
    val edgeLine = lerp(color, EDGE_BASE, 0.08f)
    val shape = RoundedCornerShape(20.dp)
    val label = "${board.title}, $open offen" + if (fresh > 0) ", $fresh neu" else ""
    var bounds by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    Box(modifier.fillMaxWidth().padding(bottom = (maxOf(n - 1, 0) * 5 + 20).dp)) {
        for (k in n - 1 downTo 1) {
            Box(
                Modifier.matchParentSize().offset(y = (k * 5).dp).padding(horizontal = (k * 1.2f).dp).clip(shape).background(edge)
                    .drawBehind { drawLine(edgeLine, Offset(0f, size.height - 0.75.dp.toPx()), Offset(size.width, size.height - 0.75.dp.toPx()), 1.5.dp.toPx()) },
            )
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = 124.dp).clip(shape).background(color)
                .onGloballyPositioned { bounds = it.boundsInRoot() }
                .combinedClickable(role = Role.Button, onLongClickLabel = "Farbe und Reihenfolge ändern", onLongClick = onLongClick, onClick = { onClick(bounds) }).semantics(mergeDescendants = true) { contentDescription = label }
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Text(
                    board.title, color = OnPastel, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                )
                Text(open.toString(), color = OnPastel, fontFamily = Fraunces, fontSize = 48.sp, lineHeight = 40.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
            }
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    if (next != null) {
                        Text(if (next.due != null) "Als Nächstes, ${relDay(next.due, today)}" else "Ohne Frist", color = OnPastel, fontSize = 14.sp, lineHeight = 18.sp)
                        Text(next.title, color = OnPastel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else Text("Alles erledigt", color = OnPastel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (fresh > 0) Text(
                    "$fresh neu", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(OnPastel).padding(horizontal = 11.dp, vertical = 4.dp),
                )
            }
        }
    }
}
