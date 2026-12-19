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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.theo687.deck.ui.boards.BoardsScreen
import de.theo687.deck.ui.login.LoginScreen
import de.theo687.deck.ui.tasks.TasksScreen
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeckTheme(mode = ThemeMode.Dark) {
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

private enum class Tab(val label: String) { Boards("Boards"), Tasks("Aufgaben") }

@Composable
private fun MainShell(vm: MainViewModel, me: String) {
    var tab by rememberSaveable { mutableStateOf(Tab.Tasks) }
    val boards by vm.boards.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(selected = tab == it, onClick = { tab = it }, icon = {}, label = { Text(it.label) }, alwaysShowLabel = true)
                }
            }
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.Boards -> BoardsScreen(boards, onLogout = vm::logout)
                Tab.Tasks -> TasksScreen(tasks, me, onToggle = { vm.togglePerson(it, me) })
            }
        }
    }
}
