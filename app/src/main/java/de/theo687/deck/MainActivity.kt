package de.theo687.deck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import de.theo687.deck.ui.boards.CardDetailScreen
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Box
import androidx.activity.compose.BackHandler
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.theo687.deck.ui.boards.BoardScreen
import de.theo687.deck.ui.boards.BoardsScreen
import de.theo687.deck.ui.changes.ChangesScreen
import de.theo687.deck.ui.login.LoginScreen
import de.theo687.deck.ui.settings.SettingsScreen
import de.theo687.deck.ui.tasks.TasksScreen
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val mode = runCatching { ThemeMode.valueOf(settings.themeMode) }.getOrDefault(ThemeMode.Dark)
            DeckTheme(mode = mode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val session by vm.session.collectAsStateWithLifecycle()
                    if (session == null) {
                        val loginUi by vm.loginUi.collectAsStateWithLifecycle()
                        LoginScreen(loginUi, onStart = vm::startLogin, onCancel = vm::cancelLogin)
                    } else {
                        MainShell(vm, me = session!!.loginName)
                    }
                }
            }
        }
    }
}

private enum class Tab(val label: String) { Boards("Boards"), Tasks("Aufgaben"), Changes("Änderungen"), Settings("Einstellungen") }

@Composable
private fun MainShell(vm: MainViewModel, me: String) {
    var tab by rememberSaveable { mutableStateOf(Tab.Tasks) }
    var openBoardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openBoardTitle by rememberSaveable { mutableStateOf("") }
    var openCardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var askDoneStack by remember { mutableStateOf<UiEvent.AskCreateDoneStack?>(null) }
    val boards by vm.boards.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val pending by vm.pendingCount.collectAsStateWithLifecycle()
    val comments by vm.comments.collectAsStateWithLifecycle()
    val changeEvents by vm.changeEvents.collectAsStateWithLifecycle()
    val unread by vm.unreadEvents.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is UiEvent.Message -> {
                    val r = snackbar.showSnackbar(e.text, actionLabel = if (e.undoCardId != null) "Rückgängig" else null, duration = SnackbarDuration.Short)
                    if (r == SnackbarResult.ActionPerformed && e.undoCardId != null) vm.toggleDone(e.undoCardId, fromUndo = true)
                }
                is UiEvent.AskCreateDoneStack -> askDoneStack = e
            }
        }
    }

    // Zurück schließt zuerst die Karte, dann das Board.
    BackHandler(enabled = openCardId != null) { openCardId = null }
    BackHandler(enabled = openCardId == null && openBoardId != null) { openBoardId = null }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (openBoardId == null && openCardId == null) {
                NavigationBar {
                    Tab.entries.forEach {
                        NavigationBarItem(
                            selected = tab == it, onClick = { tab = it }, icon = {},
                            label = { Text(if (it == Tab.Changes && unread > 0) "${it.label} ($unread)" else it.label, maxLines = 1) },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            AnimatedContent(
                targetState = Triple(openCardId, openBoardId, tab),
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "screen",
            ) { (cardId, boardId, currentTab) ->
            when {
                cardId != null -> {
                    val card by remember(cardId) { vm.card(cardId) }.collectAsStateWithLifecycle(null)
                    val c = card
                    val stacks by remember(c?.boardId) { vm.stacks(c?.boardId ?: -1) }.collectAsStateWithLifecycle(emptyList())
                    LaunchedEffect(cardId) { vm.loadComments(cardId) }
                    if (c != null) {
                        CardDetailScreen(
                            card = c, stacks = stacks, comments = comments,
                            onBack = { openCardId = null },
                            onSave = { t, d, due -> vm.updateCard(cardId, t, d, due) },
                            onMove = { vm.moveCard(cardId, it) },
                            onTick = { vm.toggleDone(cardId) },
                            onComment = { vm.addComment(cardId, it) },
                        )
                    }
                }
                boardId != null -> {
                    val stacks by remember(boardId) { vm.stacks(boardId) }.collectAsStateWithLifecycle(emptyList())
                    val cards by remember(boardId) { vm.boardCards(boardId) }.collectAsStateWithLifecycle(emptyList())
                    BoardScreen(
                        title = openBoardTitle, stacks = stacks, cards = cards,
                        onBack = { openBoardId = null },
                        onOpenCard = { openCardId = it },
                        onTick = { vm.toggleDone(it) },
                        onCreate = { stackId, t -> vm.createCard(boardId, stackId, t) },
                    )
                }
                currentTab == Tab.Boards -> BoardsScreen(boards, onOpen = { openBoardId = it.id; openBoardTitle = it.title }, onLogout = vm::logout)
                currentTab == Tab.Changes -> ChangesScreen(changeEvents, onOpenCard = { openCardId = it }, onSeen = vm::markEventsRead)
                currentTab == Tab.Settings -> SettingsScreen(settings, account = me, onChange = vm::updateSettings, onLogout = vm::logout)
                else -> TasksScreen(tasks, me, onToggle = { vm.togglePerson(it, me) }, onTick = { vm.toggleDone(it) }, onOpen = { openCardId = it })
            }
            }
            if (pending > 0) {
                Text(
                    "$pending Änderung(en) warten auf Synchronisierung",
                    style = MaterialTheme.typography.labelMedium,
                    color = DeckTheme.colors.warn,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                )
            }
        }
    }

    askDoneStack?.let { ask ->
        AlertDialog(
            onDismissRequest = { askDoneStack = null },
            title = { Text("Spalte „Erledigt“ fehlt") },
            text = { Text("Dieses Board hat keine Spalte „Erledigt“. Soll ich sie anlegen und die Karte dorthin verschieben?") },
            confirmButton = { TextButton(onClick = { vm.createDoneStackAndMark(ask.boardId, ask.cardId); askDoneStack = null }) { Text("Anlegen") } },
            dismissButton = { TextButton(onClick = { askDoneStack = null }) { Text("Abbrechen") } },
        )
    }
}
