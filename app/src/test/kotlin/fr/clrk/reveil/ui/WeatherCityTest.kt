package fr.clrk.reveil.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import fr.clrk.reveil.ReveilApp
import fr.clrk.reveil.display.Place
import fr.clrk.reveil.weather.WeatherRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** Longer than the city screen takes to leave. */
private const val CLOSE_MS = 2000L

/** Choosing a city from the alarm list shows it there as soon as the city screen closes. */
@RunWith(RobolectricTestRunner::class)
@Config(application = ListTestApp::class, sdk = [SDK])
class WeatherCityTest {
    @get:Rule
    val screen = createAndroidComposeRule<MainActivity>()

    init {
        ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("ui", Context.MODE_PRIVATE).edit { putBoolean("onboarded", true) }
    }

    @Test
    fun `la ville choisie remplace l'invitation sur la liste`() {
        screen.onNodeWithText("Ajouter la météo du matin").performSemanticsAction(SemanticsActions.OnClick)
        screen.onNodeWithText("Météo du matin").assertExists()
        // What the city screen does once a city is picked, without the network.
        WeatherRepository(screen.activity).places.choose(Place("Lyon", 45.75, 4.85))
        screen.runOnUiThread { screen.activity.onBackPressedDispatcher.onBackPressed() }
        screen.mainClock.advanceTimeBy(CLOSE_MS)
        screen.waitForIdle()

        screen.onNodeWithText("Lyon", substring = true).assertExists()
        screen.onNodeWithText("Ajouter la météo du matin").assertDoesNotExist()
    }
}

/** The app, with the background work it schedules at start run in place. */
class ListTestApp : ReveilApp() {
    override fun onCreate() {
        WorkManager.initialize(this, Configuration.Builder().setExecutor(Runnable::run).build())
        super.onCreate()
    }
}
