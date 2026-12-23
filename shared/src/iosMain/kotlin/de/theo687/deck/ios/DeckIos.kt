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
import de.theo687.deck.ui.settings.SettingsPlatform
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

    fun viewController(): UIViewController {
        statusBarListener = host::setDarkStatusBarIcons
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) = host.openUrl(uri)
        }
        val ui = DeckUiPlatform(
            settings = { _, _ ->
                SettingsPlatform(canPostNotifications = false, onRequestNotifications = {}, onColorsCopied = {}, updates = {}, battery = {})
            },
        )
        return ComposeUIViewController {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) { DeckRoot(viewModel, ui) }
        }
    }

    /** Wischen vom linken Rand. */
    fun back() = BackDispatcher.back()
}
