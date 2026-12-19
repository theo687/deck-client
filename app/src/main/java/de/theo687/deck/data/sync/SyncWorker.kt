package de.theo687.deck.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.theo687.deck.DeckApp
import androidx.glance.appwidget.updateAll
import de.theo687.deck.data.remote.DeckApiException
import de.theo687.deck.widget.DeckTasksWidget
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Periodischer Abgleich: Warteschlange senden, Stand laden, Änderungen erkennen, benachrichtigen. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as DeckApp
        val creds = app.credentialStore.load() ?: return Result.success()
        val repo = app.repository(creds)
        return try {
            val events = repo.refresh() + runCatching { repo.syncNotifications() }.getOrDefault(emptyList())
            if (app.settings.load().notificationsEnabled) Notifier.show(applicationContext, events)
            DeckTasksWidget().updateAll(applicationContext)
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: DeckApiException) {
            if (e.code == 401 || e.code == 403) Result.failure() else Result.retry()
        }
    }
}

object SyncScheduler {
    private const val NAME = "deck_sync"

    /** Plant den periodischen Abgleich neu bzw. bricht ihn ab. Android erlaubt mindestens 15 Minuten. */
    fun apply(context: Context, settings: SettingsState, loggedIn: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!loggedIn || !settings.syncEnabled) {
            wm.cancelUniqueWork(NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<SyncWorker>(settings.intervalMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
