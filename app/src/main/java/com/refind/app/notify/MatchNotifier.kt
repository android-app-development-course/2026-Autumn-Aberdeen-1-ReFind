package com.refind.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.refind.app.MainActivity
import com.refind.app.R
import com.refind.app.ui.AppLanguage

/**
 * Local notification fired when a newly submitted report produces a match.
 * Fully on-device (no push): the matcher runs at submission time, so the
 * notification is just the system surface for a result we already computed.
 *
 * The permission is never requested from the UI — if the user hasn't
 * granted notifications, the call is a silent no-op, keeping the demo
 * recording free of permission dialogs.
 */
object MatchNotifier {

    private const val CHANNEL_ID = "matches"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.notif_channel_desc) }
        manager.createNotificationChannel(channel)
    }

    /** Fired from the background executor after a report creates a match. */
    fun notifyMatch(context: Context, score: Int, itemTitle: String, peerName: String) {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        if (!granted) return

        // Resolve through a locale-patched context, same mechanism as tr():
        // the notification follows the in-app language, not the system one.
        val config = android.content.res.Configuration(context.resources.configuration)
        config.setLocale(java.util.Locale(AppLanguage.current))
        val localized = context.createConfigurationContext(config)
        val title = localized.getString(R.string.notif_match_title)
        val text = localized.getString(R.string.notif_match_body, itemTitle, peerName, score)
        val tapIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(score, notification) }
    }
}
