package de.theo687.deck.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.LoginUi
import de.theo687.deck.R
import de.theo687.deck.ui.common.DeckIcon
import de.theo687.deck.ui.common.PrimaryButton
import de.theo687.deck.ui.theme.DeckTheme

@Composable
fun LoginScreen(state: LoginUi, onStart: (String) -> Unit, onCancel: () -> Unit) {
    var server by rememberSaveable { mutableStateOf("") }
    val uri = LocalUriHandler.current
    val c = DeckTheme.colors

    // Browser genau einmal pro Anmeldeversuch öffnen.
    val waitingUrl = (state as? LoginUi.Waiting)?.loginUrl
    LaunchedEffect(waitingUrl) { waitingUrl?.let(uri::openUri) }

    Column(Modifier.fillMaxSize().background(c.head).statusBarsPadding()) {
        Spacer(Modifier.height(34.dp))
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(MaterialTheme.colorScheme.background),
        ) {
            Column(
                Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 40.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.size(68.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { DeckIcon(R.drawable.ic_board, tint = c.accentInk, size = 34.dp) }
                Spacer(Modifier.height(24.dp))
                Text("Deine Boards, immer dabei.", style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Verbinde dich mit deiner Nextcloud, um Karten zu sehen und über Änderungen informiert zu werden.",
                    color = c.ink2,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(28.dp))
                when (state) {
                    is LoginUi.Waiting -> {
                        Text("Warte auf Bestätigung im Browser …", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(onClick = { uri.openUri(state.loginUrl) }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Browser erneut öffnen") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) { Text("Abbrechen") }
                    }
                    else -> {
                        OutlinedTextField(
                            value = server,
                            onValueChange = { server = it },
                            label = { Text("Server-Adresse") },
                            placeholder = { Text("https://cloud.beispiel.de") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state is LoginUi.Failed) {
                            Text(state.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton("Verbinden", onClick = { onStart(server) }, enabled = server.isNotBlank())
                    }
                }
                Text(
                    "Du meldest dich im Browser an. Dein Passwort sieht die App nie.",
                    color = c.ink2,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
