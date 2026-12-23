package de.theo687.deck.ios

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.window.ComposeUIViewController
import androidx.room.Room
import de.theo687.deck.DeckRoot
import de.theo687.deck.DeckUiPlatform
import de.theo687.deck.MainViewModel
import de.theo687.deck.data.KeyValueStore
import de.theo687.deck.data.auth.CredentialStorage
import de.theo687.deck.data.local.DeckDatabase
import de.theo687.deck.data.local.createDeckDatabase
import de.theo687.deck.ui.common.BackDispatcher
import de.theo687.deck.ui.common.statusBarListener
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.UIKit.UIViewController

/** Einstiegspunkt für die Swift-Hülle. Genau eine Instanz pro Prozess. */
class DeckIos(
    private val host: IosHost,
    credentials: CredentialStorage,
    settingsStore: KeyValueStore,
    metaStore: KeyValueStore,
    databasePath: String,
) {
    private val database = createDeckDatabase(Room.databaseBuilder<DeckDatabase>(name = databasePath))
    private val platform = IosDeckPlatform(host, credentials, settingsStore, metaStore, database.dao())
    private val viewModel by lazy { MainViewModel(platform) }
    private val scope = MainScope()
    private val meta = metaStore

    init {
        platform.scheduleSync(platform.settings.load(), loggedIn = credentials.load() != null)
    }

    /** Abgleich aus einem iOS-Hintergrundfenster; die Rückgabe bricht ihn ab, wenn die Zeit ausläuft. */
    fun backgroundRefresh(done: (Boolean) -> Unit): () -> Unit {
        // iOS führt jeden Auftrag nur einmal aus, also gleich den nächsten einplanen.
        platform.scheduleSync(platform.settings.load(), loggedIn = platform.credentials.load() != null)
        val job = scope.launch {
            var success = false
            try {
                success = runCatching { backgroundSync(platform, host) }.getOrDefault(false)
            } finally {
                done(success)
            }
        }
        return { job.cancel() }
    }

    fun viewController(): UIViewController {
        statusBarListener = host::setDarkStatusBarIcons
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) = host.openUrl(uri)
        }
        val ui = DeckUiPlatform(
            settings = { _, onChange -> iosSettingsPlatform(host, onChange) },
            effects = { _, _ -> IosNotificationPrompt(host, meta, viewModel) },
        )
        return ComposeUIViewController {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) { DeckRoot(viewModel, ui) }
        }
    }

    /** Wischen vom linken Rand. */
    fun back() = BackDispatcher.back()
}
