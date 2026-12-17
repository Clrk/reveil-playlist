package fr.clrk.reveil.update

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import fr.clrk.reveil.R
import fr.clrk.reveil.alarm.RingChannels
import fr.clrk.reveil.display.UpdateBanner
import fr.clrk.reveil.ui.ChangesPanel
import fr.clrk.reveil.ui.MainActivity

/**
 * Android closes the app to install a new version and does not open it again. A quiet notification says the new
 * version is there and opens the app on « Ce qui change » in one touch; the downloaded APK is removed from the
 * phone's Downloads.
 */
class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val updater = Updater(context)
        runCatching { updater.forgetDownloads() }
        val (title, text) = UpdateBanner.installed(updater.version)
        val app = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(ChangesPanel.ASKED, true)
        val open = PendingIntent.getActivity(context, 0, app, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, RingChannels.REMINDER)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification)
    }

    private companion object {
        /** The same slot as « Nouvelle version disponible », which it replaces. */
        const val NOTIFICATION = 7
    }
}
