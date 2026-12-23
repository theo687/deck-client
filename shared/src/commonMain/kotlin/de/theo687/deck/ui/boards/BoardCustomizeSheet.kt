package de.theo687.deck.ui.boards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.ui.common.OutlineButton
import de.theo687.deck.ui.common.boardColor
import de.theo687.deck.ui.theme.DeckTheme

/** Helle Töne, auf denen die dunkle Schrift der Boards lesbar bleibt. */
private val SWATCHES = listOf(
    "d5dc7c" to "Limette", "c6b8ea" to "Flieder", "f4b06a" to "Apricot", "8fccb8" to "Mint", "a9c4eb" to "Himmelblau",
    "f2a6b3" to "Rosé", "f0d46a" to "Senf", "a8d58f" to "Salbei", "e8998d" to "Koralle", "cfcac0" to "Stein",
)

/** Eigene Farbe und Reihenfolge eines Boards; beides gilt nur auf diesem Gerät. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BoardCustomizeSheet(
    title: String,
    color: Color,
    ownColor: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onColor: (String?) -> Unit,
    onMove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = DeckTheme.colors
    // Eigener Zustand: Entspricht die Wahl der Serverfarbe, ändert sich an den Boards nichts.
    var chosen by remember { mutableStateOf(ownColor) }
    fun choose(hex: String?) {
        chosen = hex
        onColor(hex)
    }
    val ink = MaterialTheme.colorScheme.onBackground
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.padding(top = 6.dp).size(22.dp).clip(CircleShape).background(color))
                Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium))
            }
            Text("Gilt nur für dich auf diesem Gerät, auch bei geteilten Boards.", color = c.ink2, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SWATCHES.forEach { (hex, name) ->
                    val on = chosen == hex
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(boardColor(hex))
                            .border(if (on) 3.dp else 0.dp, if (on) ink else Color.Transparent, CircleShape)
                            .clickable(role = Role.RadioButton) { choose(hex) }
                            .semantics { contentDescription = "Farbe $name"; selected = on },
                    )
                }
            }
            OutlineButton("Farbe vom Server", { choose(null) }, Modifier.padding(top = 16.dp).alpha(if (chosen == null) 0.5f else 1f))
            Text("Reihenfolge", fontSize = 16.5.sp, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Nach oben", { if (canMoveUp) onMove(-1) }, Modifier.weight(1f).alpha(if (canMoveUp) 1f else 0.5f))
                OutlineButton("Nach unten", { if (canMoveDown) onMove(1) }, Modifier.weight(1f).alpha(if (canMoveDown) 1f else 0.5f))
            }
        }
    }
}
