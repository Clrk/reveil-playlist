package fr.clrk.reveil.alarm

import android.app.Activity
import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** The host's ringing screen. */
class RingScreen : Activity()

/** The host's home screen, which the ringing notification must not open. */
class HomeScreen : Activity()

/** A host that only gives what the notification reads. */
class NotificationHost : Application(), RingHost {
    override val alarms get() = unused()
    override val playlists get() = unused()
    override val streams get() = unused()
    override val downloads get() = unused()
    override val ringScreen = RingScreen::class.java
    override val homeScreen = HomeScreen::class.java
    override val notificationIcon = android.R.drawable.ic_lock_idle_alarm
    override val display get() = unused()
    override fun alarmsChanged() = Unit

    private fun unused(): Nothing = error("not read by the notification")
}

/**
 * When the phone is unlocked and in use, Android shows the ringing notification as a banner instead of the
 * ringing screen: touching it must open that screen, and its buttons snooze or stop.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = NotificationHost::class, sdk = [SDK])
class RingNotificationTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `toucher la notification ouvre l'écran de sonnerie`() {
        val notification = context.ringNotification("Réveil", canSnooze = true)

        val touch = notification.contentIntent

        assertNotNull("la notification ne s'ouvre pas au toucher", touch)
        assertEquals(RingScreen::class.java.name, shadowOf(touch).savedIntent.component?.className)
    }

    @Test
    fun `téléphone verrouillé, la sonnerie s'affiche en plein écran`() {
        val notification = context.ringNotification("Réveil", canSnooze = true)

        assertSame(notification.contentIntent, notification.fullScreenIntent)
    }

    @Test
    fun `la notification propose Snooze et Arrêter`() {
        val notification = context.ringNotification("Réveil", canSnooze = true)

        assertEquals(listOf("Snooze", "Arrêter"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `sans snooze restant, seul Arrêter reste`() {
        val notification = context.ringNotification("Réveil", canSnooze = false)

        assertEquals(listOf("Arrêter"), notification.actions.map { it.title.toString() })
    }
}
