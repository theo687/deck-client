package de.theo687.deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.auth.LoginFailedException
import de.theo687.deck.data.auth.LoginFlowV2
import de.theo687.deck.data.local.BoardEntity
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.ui.tasks.Person
import de.theo687.deck.ui.tasks.TaskGroup
import de.theo687.deck.ui.tasks.TaskItem
import de.theo687.deck.ui.tasks.allPeople
import de.theo687.deck.ui.tasks.buildTasks
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface LoginUi {
    data object Idle : LoginUi
    data class Waiting(val loginUrl: String) : LoginUi
    data class Failed(val message: String) : LoginUi
}

data class TasksUi(
    val people: List<Person> = emptyList(),
    val selected: Set<String> = emptySet(),
    val groups: Map<TaskGroup, List<TaskItem>> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val deckApp = app as DeckApp
    private val loginFlow = LoginFlowV2()

    val session = MutableStateFlow<Credentials?>(deckApp.credentialStore.load())
    val loginUi = MutableStateFlow<LoginUi>(LoginUi.Idle)
    val refreshing = MutableStateFlow(false)
    val refreshError = MutableStateFlow<String?>(null)

    private val repository: StateFlow<DeckRepository?> = session
        .map { c -> c?.let { DeckRepository(DeckApi(it), deckApp.database.dao()) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** null = Standard: nur „Ich“. */
    private val selection = MutableStateFlow<Set<String>?>(null)

    val boards: StateFlow<List<BoardEntity>> = repository
        .flatMapLatest { it?.boards ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val tasks: StateFlow<TasksUi> = repository.flatMapLatest { repo ->
        if (repo == null) flowOf(TasksUi())
        else combine(repo.taskRows, repo.assignees, selection, session) { rows, assignees, sel, creds ->
            val me = creds?.loginName.orEmpty()
            val effective = sel ?: setOf(me)
            TasksUi(
                people = allPeople(assignees, me),
                selected = effective,
                groups = buildTasks(rows, assignees, effective, LocalDate.now().toEpochDay()),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TasksUi())

    private var loginJob: Job? = null

    init {
        if (session.value != null) refresh()
    }

    fun startLogin(serverInput: String) {
        loginJob?.cancel()
        loginJob = viewModelScope.launch {
            try {
                val s = loginFlow.start(serverInput)
                loginUi.value = LoginUi.Waiting(s.loginUrl)
                val creds = loginFlow.awaitCredentials(s)
                deckApp.credentialStore.save(creds)
                session.value = creds
                loginUi.value = LoginUi.Idle
                refresh()
            } catch (e: LoginFailedException) {
                loginUi.value = LoginUi.Failed(e.message ?: "Anmeldung fehlgeschlagen")
            }
        }
    }

    fun cancelLogin() {
        loginJob?.cancel()
        loginUi.value = LoginUi.Idle
    }

    fun togglePerson(uid: String, me: String) = selection.update { cur ->
        val set = (cur ?: setOf(me)).toMutableSet()
        if (!set.add(uid)) set.remove(uid)
        set
    }

    fun refresh() {
        val repo = repository.value ?: return
        viewModelScope.launch {
            refreshing.value = true
            refreshError.value = null
            try {
                repo.refresh()
            } catch (e: Exception) {
                refreshError.value = e.message ?: "Aktualisieren fehlgeschlagen"
            } finally {
                refreshing.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            deckApp.credentialStore.clear()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { deckApp.database.clearAllTables() }
            selection.value = null
            session.value = null
        }
    }
}
