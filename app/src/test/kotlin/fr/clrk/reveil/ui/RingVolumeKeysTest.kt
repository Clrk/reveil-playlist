package fr.clrk.reveil.ui

import android.app.Application
import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** On the ringing screen, the volume keys turn the alarm up or down, where the music plays. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class RingVolumeKeysTest {
    @Test
    fun `les touches de volume règlent le volume du réveil`() {
        val activity = Robolectric.buildActivity(RingActivity::class.java).create().get()

        assertEquals(AudioManager.STREAM_ALARM, activity.volumeControlStream)
    }
}
