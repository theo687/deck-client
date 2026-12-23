package de.theo687.deck

import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.KeyValueStore
import de.theo687.deck.data.auth.CredentialStorage
import de.theo687.deck.data.auth.Credentials
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.local.DeckDao
import de.theo687.deck.data.remote.AttachmentDto
import de.theo687.deck.data.remote.DeckApi
import de.theo687.deck.data.sync.AppSettings
import de.theo687.deck.data.sync.SettingsState

/** Alles, was die gemeinsame App von der jeweiligen Plattform braucht. */
interface DeckPlatform {
    val credentials: CredentialStorage
    val settings: AppSettings
    val meta: KeyValueStore
    val dao: DeckDao

    fun repository(credentials: Credentials) = DeckRepository(DeckApi(credentials), dao, meta, credentials.loginName)

    /** Plant den Hintergrundabgleich neu bzw. bricht ihn ab. */
    fun scheduleSync(settings: SettingsState, loggedIn: Boolean)

    /** Homescreen-Widgets neu zeichnen (nur Android). */
    suspend fun refreshWidgets() = Unit

    /** Anhang herunterladen und in einer passenden App öffnen. */
    suspend fun openAttachment(repository: DeckRepository, card: CardEntity, attachment: AttachmentDto)
}
