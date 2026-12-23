package de.theo687.deck.ui.login

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.LoginUi
import de.theo687.deck.ui.boards.DeckField
import de.theo687.deck.ui.common.OutlineButton
import de.theo687.deck.ui.common.PrimaryButton
import de.theo687.deck.ui.common.errOnHead
import de.theo687.deck.ui.common.SystemBarIcons
import de.theo687.deck.ui.theme.DeckTheme
import de.theo687.deck.ui.theme.Fraunces
import de.theo687.deck.ui.theme.OnPastel

private class FanCard(val color: Color, val angle: Float, val day: String, val month: String, val title: String)

private val FAN = listOf(
    FanCard(Color(0xFF8FCCB8), -21f, "4", "Jan", "Zertifikate erneuern"),
    FanCard(Color(0xFFF4B06A), -7f, "31", "Dez", "Flug nach Porto buchen"),
    FanCard(Color(0xFFC6B8EA), 7f, "15", "Jan", "Belege für Werbungskosten scannen"),
    FanCard(Color(0xFFD5DC7C), 21f, "24", "Dez", "Geschenk für Mama abholen"),
)

/** Anmeldung: vier Karten fächern sich auf, darunter Überschrift, Serveradresse und Knopf. */
@Composable
fun LoginScreen(state: LoginUi, onStart: (String) -> Unit, onCancel: () -> Unit, onClose: (() -> Unit)? = null) {
    // Gesetzt, wenn neben einem bestehenden Konto ein weiteres angemeldet wird.
    var server by rememberSaveable { mutableStateOf("") }
    val uri = LocalUriHandler.current
    val c = DeckTheme.colors

    // Browser genau einmal pro Anmeldeversuch öffnen.
    val waitingUrl = (state as? LoginUi.Waiting)?.loginUrl
    LaunchedEffect(waitingUrl) { waitingUrl?.let(uri::openUri) }

    val fan = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fan.animateTo(1f, tween(800, delayMillis = 100, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f))) }

    SystemBarIcons(c.head, c.head)
    Column(Modifier.fillMaxSize().background(c.head).statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 250.dp).padding(top = 12.dp), contentAlignment = Alignment.Center) {
            FAN.forEach { f ->
                Box(
                    Modifier.size(width = 158.dp, height = 214.dp).alpha(fan.value)
                        .graphicsLayer { rotationZ = f.angle * fan.value; transformOrigin = TransformOrigin(0.5f, 1.35f); translationY = (1f - fan.value) * 60.dp.toPx() }
                        .drawBehind { drawRoundRect(Color.Black.copy(alpha = 0.18f), Offset(-5.dp.toPx(), 5.dp.toPx()), size, CornerRadius(18.dp.toPx())) }
                        .clip(RoundedCornerShape(18.dp)).background(f.color).padding(14.dp),
                ) {
                    Column {
                        Text(f.day, color = OnPastel, fontFamily = Fraunces, fontSize = 52.sp, lineHeight = 47.sp, fontWeight = FontWeight.Medium)
                        Text(f.month, color = OnPastel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(f.title, color = OnPastel, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.BottomStart))
                }
            }
        }
        Text(if (onClose != null) "Weiteres Konto." else "Deine Boards, immer dabei.", color = c.headInk, style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(bottom = 12.dp))
        Text(
            "Verbinde deine Nextcloud. Du meldest dich im Browser an, dein Passwort sieht die App nie.",
            color = c.headInk.copy(alpha = 0.78f), fontSize = 15.sp, lineHeight = 21.sp,
        )
        when (state) {
            is LoginUi.Waiting -> {
                Text("Warte auf Bestätigung im Browser …", color = c.headInk, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 22.dp, bottom = 16.dp))
                OutlineButton("Browser erneut öffnen", { uri.openUri(state.loginUrl) })
                OutlineButton("Abbrechen", onCancel, Modifier.padding(top = 8.dp))
            }
            else -> {
                DeckField(
                    server, { server = it }, "https://cloud.beispiel.de", Modifier.padding(top = 20.dp, bottom = 10.dp),
                    keyboardType = KeyboardType.Uri, onDone = { if (server.isNotBlank()) onStart(server) },
                )
                if (state is LoginUi.Failed) Text(state.message, color = errOnHead(c.head), modifier = Modifier.padding(bottom = 8.dp))
                PrimaryButton("Im Browser anmelden", onClick = { onStart(server) }, enabled = server.isNotBlank())
                if (onClose != null) {
                    Text(
                        "Ist der Browser noch mit dem ersten Konto auf demselben Server angemeldet, melde dich dort vorher ab.",
                        color = c.headInk.copy(alpha = 0.78f), fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 10.dp),
                    )
                    OutlineButton("Zurück", onClose)
                }
            }
        }
    }
}
