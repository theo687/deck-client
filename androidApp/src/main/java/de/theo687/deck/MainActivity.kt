package de.theo687.deck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.theo687.deck.data.update.UpdateCheck
import de.theo687.deck.data.update.Updater
import de.theo687.deck.ui.settings.NotificationPermissionPrompt
import de.theo687.deck.ui.settings.androidSettingsPlatform
import de.theo687.deck.ui.settings.checkForUpdate
import de.theo687.deck.widget.updateWidgets
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel(AndroidDeckPlatform(application as DeckApp)) } }
    }

    /** Vom Widget: Board öffnen, optional gleich „Neue Karte“. Wird in der Shell verbraucht. */
    private var widgetBoard by mutableStateOf<Pair<Long, Boolean>?>(null)

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        readWidgetIntent(intent)
    }

    /** Beim Verlassen der App stehen Änderungen an Karten, Farben oder Anmeldung sofort in den Widgets. */
    override fun onStop() {
        super.onStop()
        lifecycleScope.launch { runCatching { updateWidgets(applicationContext) } }
    }

    private fun readWidgetIntent(intent: android.content.Intent?) {
        val id = intent?.getLongExtra(EXTRA_BOARD_ID, -1L) ?: -1L
        val slot = intent?.getIntExtra(EXTRA_ACCOUNT, -1) ?: -1
        if (slot >= 0) vm.switchAccount(slot)
        if (id > 0) widgetBoard = id to (intent?.getBooleanExtra(EXTRA_NEW_CARD, false) == true)
        intent?.removeExtra(EXTRA_BOARD_ID)
        intent?.removeExtra(EXTRA_ACCOUNT)
    }

    companion object {
        const val EXTRA_BOARD_ID = "deck.board_id"
        const val EXTRA_NEW_CARD = "deck.new_card"
        const val EXTRA_ACCOUNT = "deck.account"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readWidgetIntent(intent)
        enableEdgeToEdge()
        val ui = DeckUiPlatform(
            settings = { _, onChange -> androidSettingsPlatform(onChange) },
            effects = { snackbar, openSettings -> AndroidEffects(vm, snackbar, openSettings) },
        )
        setContent {
            DeckRoot(vm, ui, widgetBoard = widgetBoard, onWidgetBoardHandled = { widgetBoard = null })
        }
    }
}

/** Berechtigungsabfrage nach dem Login und höchstens alle 12 Stunden eine stille Update-Suche. */
@androidx.compose.runtime.Composable
private fun AndroidEffects(vm: MainViewModel, snackbar: SnackbarHostState, openSettings: () -> Unit) {
    val app = LocalContext.current.applicationContext as DeckApp
    NotificationPermissionPrompt(
        alreadyAsked = app.meta.getBoolean("notif_permission_asked", false),
        onAsked = { app.meta.edit().putBoolean("notif_permission_asked", true).apply() },
        onResult = { granted -> vm.updateSettings { it.copy(notificationsEnabled = granted) } },
    )
    LaunchedEffect(Unit) {
        val last = app.meta.getLong("update_last_check", 0L)
        if (Updater.isSupported(app) && System.currentTimeMillis() - last > 12 * 3600_000L) {
            val result = runCatching { checkForUpdate(app) }.getOrNull()
            if (result != null) app.meta.edit().putLong("update_last_check", System.currentTimeMillis()).apply()
            if (result is UpdateCheck.Available) {
                val r = snackbar.showSnackbar("Update ${result.info.version} verfügbar", actionLabel = "Ansehen", duration = SnackbarDuration.Long)
                if (r == SnackbarResult.ActionPerformed) openSettings()
            }
        }
    }
}
