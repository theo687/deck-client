package de.theo687.deck

import de.theo687.deck.data.AccountStorage
import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.remote.AttachmentDto
import de.theo687.deck.data.sync.AppSettings
import de.theo687.deck.data.sync.SettingsState

/** Alles, was die gemeinsame App von der jeweiligen Plattform braucht. */
interface DeckPlatform : AccountStorage {
    val settings: AppSettings

    /** Plant den Hintergrundabgleich neu bzw. bricht ihn ab. */
    fun scheduleSync(settings: SettingsState, loggedIn: Boolean)

    /** Homescreen-Widgets neu zeichnen (nur Android). */
    suspend fun refreshWidgets() = Unit

    /** Anhang herunterladen und in einer passenden App öffnen. */
    suspend fun openAttachment(repository: DeckRepository, card: CardEntity, attachment: AttachmentDto)
}
