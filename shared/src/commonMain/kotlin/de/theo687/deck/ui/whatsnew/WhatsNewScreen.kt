package de.theo687.deck.ui.whatsnew

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.theo687.deck.data.NewsItem
import de.theo687.deck.ui.common.PrimaryButton
import de.theo687.deck.ui.common.SystemBarIcons
import de.theo687.deck.ui.theme.DeckTheme

/** Ganzseitiger Überblick über die Neuerungen, im Aufbau wie die Einstellungen. */
@Composable
fun WhatsNewScreen(items: List<NewsItem>, onClose: () -> Unit) {
    val c = DeckTheme.colors
    SystemBarIcons(c.head, MaterialTheme.colorScheme.background)
    // Surface hält Berührungen von der Oberfläche darunter fern.
    Surface(Modifier.fillMaxSize(), color = c.head, contentColor = MaterialTheme.colorScheme.onBackground) {
        Column(Modifier.statusBarsPadding()) {
            Text(
                "Was ist neu", color = c.headInk,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 42.sp, lineHeight = 44.sp),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 18.dp).semantics { heading() },
            )
            Column(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(MaterialTheme.colorScheme.background).navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            ) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp)) {
                    if (items.isEmpty()) Text("In dieser Version gibt es für dein Gerät nichts Neues.", fontSize = 15.sp, color = c.ink2, modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp))
                    items.forEach { item ->
                        Row(Modifier.padding(horizontal = 4.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.padding(top = 7.dp).size(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Column {
                                Text(item.title, fontSize = 16.5.sp)
                                Text(item.text, fontSize = 13.5.sp, color = c.ink2, lineHeight = 19.sp, modifier = Modifier.padding(top = 3.dp))
                            }
                        }
                        HorizontalDivider(color = c.line)
                    }
                }
                PrimaryButton("Los geht’s", onClose, Modifier.padding(top = 12.dp))
            }
        }
    }
}
