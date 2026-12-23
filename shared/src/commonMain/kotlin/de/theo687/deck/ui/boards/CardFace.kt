package de.theo687.deck.ui.boards

import de.theo687.deck.resources.ic_comment
import de.theo687.deck.resources.Res
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.ui.common.AvatarStack
import de.theo687.deck.ui.common.BoardSquare
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.Leaf
import de.theo687.deck.ui.common.SurfaceCard
import de.theo687.deck.ui.common.relDay
import de.theo687.deck.ui.theme.DeckTheme

/**
 * Karteikarte wie im Entwurf: links das Kalenderblatt der Frist in der Board-Farbe, rechts Titel und eine
 * Meta-Zeile (Frist, Board, Checkliste, Kommentare, Labels, Avatare). [endPadding] lässt Platz für den Abhak-Kreis.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CardFace(
    title: String,
    due: Long?,
    done: Boolean,
    today: Long,
    boardColor: Color,
    modifier: Modifier = Modifier,
    boardName: String? = null,
    checklist: ChecklistProgress? = null,
    comments: Int = 0,
    labels: List<String> = emptyList(),
    people: List<String> = emptyList(),
    endPadding: Dp = 0.dp,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val c = DeckTheme.colors
    val late = due != null && due < today && !done
    val soon = due != null && due - today in 0..1 && !done
    SurfaceCard(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 88.dp).height(IntrinsicSize.Min)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 10.dp, top = 10.dp, bottom = 10.dp, end = 10.dp + endPadding),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (due != null) Leaf(due, boardColor, late, Modifier.fillMaxHeight().alpha(if (done) 0.45f else 1f))
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(start = if (due == null) 6.dp else 0.dp, top = 3.dp, bottom = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    title, fontSize = 16.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium,
                    style = androidx.compose.material3.LocalTextStyle.current.copy(hyphens = androidx.compose.ui.text.style.Hyphens.Auto, lineBreak = androidx.compose.ui.text.style.LineBreak.Paragraph),
                    color = if (done) c.ink2 else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (late || soon) Text(
                            relDay(due!!, today), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = if (late) c.err else c.warn, modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        if (boardName != null) Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            BoardSquare(boardColor)
                            Text(boardName, fontSize = 13.sp, color = c.ink2, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        if (checklist != null) Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(checklist.total.coerceAtMost(12)) { i ->
                                    Box(Modifier.size(width = 9.dp, height = 5.dp).clip(RoundedCornerShape(2.dp)).background(if (i < checklist.done) c.ok else c.line))
                                }
                            }
                            Text("${checklist.done}/${checklist.total}", fontSize = 13.sp, color = c.ink2)
                        }
                        if (comments > 0) Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            DeckIcon(Res.drawable.ic_comment, tint = c.ink2, size = 16.dp)
                            Text("$comments", fontSize = 13.sp, color = c.ink2)
                        }
                        if (boardName == null) labels.take(3).forEach { Text(it, fontSize = 13.sp, color = c.ink2, maxLines = 1, modifier = Modifier.align(Alignment.CenterVertically)) }
                    }
                    AvatarStack(people, Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}
