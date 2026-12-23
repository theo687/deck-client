package de.theo687.deck

import android.content.Intent
import androidx.core.content.FileProvider
import de.theo687.deck.data.DeckRepository
import de.theo687.deck.data.auth.CredentialStore
import de.theo687.deck.data.local.CardEntity
import de.theo687.deck.data.remote.AttachmentDto
import de.theo687.deck.data.sync.SettingsState
import de.theo687.deck.data.sync.SyncScheduler
import de.theo687.deck.widget.updateWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidDeckPlatform(private val app: DeckApp) : DeckPlatform {
    override fun credentials(slot: Int) = CredentialStore(app, slot)
    override val settings get() = app.settings
    override val meta get() = app.metaStore
    override fun dao(slot: Int) = app.database(slot).dao()

    override fun scheduleSync(settings: SettingsState, loggedIn: Boolean) = SyncScheduler.apply(app, settings, loggedIn)

    override suspend fun refreshWidgets() = updateWidgets(app)

    override suspend fun openAttachment(repository: DeckRepository, card: CardEntity, attachment: AttachmentDto) {
        val dir = File(app.cacheDir, "attachments").apply { mkdirs() }
        val safeName = attachment.data.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "datei" }
        val file = File(dir, "${attachment.id}_$safeName")
        withContext(Dispatchers.IO) {
            file.outputStream().use { out -> repository.downloadAttachment(card, attachment) { buffer, length -> out.write(buffer, 0, length) } }
        }
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, attachment.extendedData?.mimetype ?: "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        app.startActivity(intent)
    }
}
