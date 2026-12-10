package fr.clrk.reveil.ui

import android.app.Application
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** Every screen of the app stays upright when the phone is turned. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class PortraitOnlyTest {
    @Test
    fun `chaque écran de l'app reste en portrait`() {
        val app = RuntimeEnvironment.getApplication()
        val activities = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES)
            .activities.orEmpty()
            .filter { it.name.startsWith("fr.clrk.reveil.") }

        val notPortrait = activities
            .filter { it.screenOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            .map { it.name }

        assertEquals(true, activities.isNotEmpty())
        assertEquals(emptyList<String>(), notPortrait)
    }
}
