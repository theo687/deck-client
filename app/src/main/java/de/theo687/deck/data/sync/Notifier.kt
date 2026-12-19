package de.theo687.deck.data.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import de.theo687.deck.MainActivity
import de.theo687.deck.R

object Notifier {
    private const val CHANNEL = "changes"
    private const val ID = 1001

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Änderungen in Deck", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Zuweisungen, verschobene Karten und Fristen" },
            )
        }
    }

    fun canPost(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Eine gesammelte Benachrichtigung pro Abgleich (bei einer Änderung mit deren Text als Titel). */
    fun show(context: Context, events: List<NewEvent>) {
        if (events.isEmpty() || !canPost(context)) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = if (events.size == 1) events.first().text else "${events.size} Änderungen in Deck"
        val style = NotificationCompat.InboxStyle().also { st -> events.take(6).forEach { st.addLine(it.text) } }
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(events.first().boardTitle)
            .setStyle(if (events.size > 1) style else null)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ID, n)
    }
}
