package de.theo687.deck.ui.boards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.StackEntity
import de.theo687.deck.ui.common.BackHeader
import de.theo687.deck.ui.common.formatDay
import de.theo687.deck.ui.theme.DeckTheme

/** Stapel eines Boards als wischbare Seiten, Karten mit Abhak-Kästchen, neue Karte per Button. */
@Composable
fun BoardScreen(
    title: String,
    stacks: List<StackEntity>,
    cards: List<CardEntity>,
    onBack: () -> Unit,
    onOpenCard: (Long) -> Unit,
    onTick: (Long) -> Unit,
    onCreate: (stackId: Long, title: String) -> Unit,
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    val pager = rememberPagerState { stacks.size }
    Column(Modifier.fillMaxSize()) {
        BackHeader(title, onBack)
        if (stacks.isEmpty()) {
            Text("Dieses Board hat keine Stapel.", color = DeckTheme.colors.ink2, modifier = Modifier.padding(20.dp))
            return@Column
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            stacks.indices.forEach { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(MaterialTheme.shapes.small)
                        .background(if (i == pager.currentPage) MaterialTheme.colorScheme.primary else DeckTheme.colors.line),
                )
            }
        }
        HorizontalPager(pager, modifier = Modifier.weight(1f)) { page ->
            val stack = stacks[page]
            val list = cards.filter { it.stackId == stack.id }
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Text("${stack.title} · ${list.size}", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 8.dp))
                if (list.isEmpty()) Text("Keine Karten", color = DeckTheme.colors.ink2)
                LazyColumn(Modifier.fillMaxSize()) {
                    items(list, key = { it.id }) { c -> BoardCard(c, Modifier.animateItem(), onOpen = { onOpenCard(c.id) }, onTick = { onTick(c.id) }) }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.CenterEnd) {
            ExtendedFloatingActionButton(onClick = { creating = true }) { Text("+ Karte") }
        }
    }
    if (creating) {
        var text by rememberSaveable { mutableStateOf("") }
        val target = stacks.getOrNull(pager.currentPage)
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Neue Karte in „${target?.title.orEmpty()}“") },
            text = { OutlinedTextField(text, { text = it }, label = { Text("Titel") }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = text.isNotBlank() && target != null, onClick = { onCreate(target!!.id, text); creating = false }) { Text("Anlegen") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun BoardCard(c: CardEntity, modifier: Modifier, onOpen: () -> Unit, onTick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(bottom = 10.dp).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface).clickable(onClick = onOpen).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = c.done, onCheckedChange = { onTick() })
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(c.title, style = MaterialTheme.typography.titleMedium)
            c.dueEpochDay?.let { Text(formatDay(it), style = MaterialTheme.typography.bodySmall, color = DeckTheme.colors.ink2) }
        }
    }
}
