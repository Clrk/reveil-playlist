package fr.clrk.reveil.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

/**
 * The ringing notification: full screen over the lock screen, with Snooze and Arrêter.
 * On an unlocked phone in use, Android shows it as a banner instead: touching it opens the ringing screen.
 */
internal fun Context.ringNotification(label: String?, canSnooze: Boolean): Notification {
    val ringScreen = PendingIntent.getActivity(this, 0, Intent(this, ringHost.ringScreen), RingService.FLAGS)
    return NotificationCompat.Builder(this, RingChannels.RING)
        .setSmallIcon(ringHost.notificationIcon)
        .setContentTitle(label?.ifBlank { null } ?: "Réveil")
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setOngoing(true)
        .setFullScreenIntent(ringScreen, true)
        .setContentIntent(ringScreen)
        .apply { if (canSnooze) addAction(0, "Snooze", action(RingService.ACTION_SNOOZE)) }
        .addAction(0, "Arrêter", action(RingService.ACTION_DISMISS))
        .build()
}

private fun Context.action(name: String) =
    PendingIntent.getService(this, name.hashCode(), Intent(this, RingService::class.java).setAction(name), RingService.FLAGS)
