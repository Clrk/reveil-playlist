package fr.clrk.reveil.ui

import android.app.Application
import android.view.WindowManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** The ringing screen stays lit while the music plays, whatever the phone's sleep delay. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class RingKeepsScreenOnTest {
    @Test
    fun `l'écran de sonnerie reste allumé`() {
        val activity = Robolectric.buildActivity(RingActivity::class.java).create().get()

        val flags = activity.window.attributes.flags

        assertTrue("FLAG_KEEP_SCREEN_ON absent", flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
    }
}
