package de.theo687.deck.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.data.update.UpdateCheck
import de.theo687.deck.data.update.UpdateInfo
import de.theo687.deck.data.update.Updater
import de.theo687.deck.ui.theme.DeckTheme
import kotlinx.coroutines.launch

fun installedVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty().ifEmpty { "0.0.0" }

/** Prüft auf ein neueres Release; Beta-Nutzer bekommen auch Betas angeboten. */
suspend fun checkForUpdate(context: Context, updater: Updater = Updater()): UpdateCheck {
    val current = installedVersion(context)
    return updater.check(current, includePrereleases = current.contains('-'))
}

private sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object Current : UpdateUi
    data class Available(val info: UpdateInfo) : UpdateUi
    data class Downloading(val progress: Float) : UpdateUi
    data class Failed(val message: String) : UpdateUi
}

/** Abschnitt „App-Update“ in den Einstellungen: prüfen, laden, Installer öffnen. */
@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val c = DeckTheme.colors
    val scope = rememberCoroutineScope()
    val updater = remember { Updater() }
    var ui by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }
    val version = remember { installedVersion(context) }

    fun check() {
        ui = UpdateUi.Checking
        scope.launch {
            ui = runCatching { checkForUpdate(context, updater) }.fold(
                onSuccess = { if (it is UpdateCheck.Available) UpdateUi.Available(it.info) else UpdateUi.Current },
                onFailure = { UpdateUi.Failed(it.message ?: "Prüfung fehlgeschlagen") },
            )
        }
    }

    fun install(info: UpdateInfo) {
        // Ohne Erlaubnis „Unbekannte Apps installieren“ öffnet Android sonst nur eine Fehlermeldung.
        if (!context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        ui = UpdateUi.Downloading(-1f)
        scope.launch {
            ui = runCatching {
                val apk = updater.download(context, info) { p -> ui = UpdateUi.Downloading(p) }
                context.startActivity(Updater.installIntent(context, apk))
                UpdateUi.Available(info)
            }.getOrElse { UpdateUi.Failed(it.message ?: "Download fehlgeschlagen") }
        }
    }

    LaunchedEffect(Unit) { if (Updater.isSupported(context)) check() }

    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text("App-Update", fontSize = 15.sp)
        val status = when (val s = ui) {
            UpdateUi.Idle -> "Version $version"
            UpdateUi.Checking -> "Version $version · suche nach Updates …"
            UpdateUi.Current -> "Version $version · aktuell"
            is UpdateUi.Available -> "Version ${s.info.version} ist verfügbar (installiert: $version)"
            is UpdateUi.Downloading -> "Lade Update …"
            is UpdateUi.Failed -> "Version $version · ${s.message}"
        }
        Text(status, color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 8.dp))
        if (!Updater.isSupported(context)) {
            Text("In Debug-Builds nicht verfügbar.", color = c.ink2, fontSize = 12.5.sp)
            return@Column
        }
        (ui as? UpdateUi.Downloading)?.let {
            if (it.progress >= 0f) LinearProgressIndicator(progress = { it.progress }, modifier = Modifier.fillMaxWidth())
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        val avail = ui as? UpdateUi.Available
        if (avail != null && avail.info.notes.isNotBlank()) {
            Text(avail.info.notes.take(400), color = c.ink2, fontSize = 12.5.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        OutlinedButton(
            onClick = { if (avail != null) install(avail.info) else check() },
            enabled = ui !is UpdateUi.Checking && ui !is UpdateUi.Downloading,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text(if (avail != null) "Update ${avail.info.version} installieren" else "Nach Updates suchen") }
    }
}
