package fr.clrk.reveil.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import fr.clrk.reveil.alarm.RingService
import fr.clrk.reveil.alarm.RingState
import fr.clrk.reveil.display.Farewell
import fr.clrk.reveil.display.SleeveSpot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

/** The real ringing screen, stopped and snoozed: what it asks the service, and when it closes. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class RingFarewellTest {
    @get:Rule
    val screen = createComposeRule()

    private val sent = mutableListOf<String>()
    private var ringing by mutableStateOf(true)
    private var closed = false

    @Before
    fun show() {
        screen.mainClock.autoAdvance = false
        screen.setContent {
            val door = RingDoor(sent::add, ringing, { closed = true })
            RingScreen(RingState.Ui("10 min"), elapsed = Duration.ofSeconds(60), sleeve = SleeveSpot.RIGHT_WALL, door = door)
        }
        screen.mainClock.advanceTimeBy(100)
    }

    private fun later(ms: Long) = screen.mainClock.advanceTimeBy(ms)

    @Test
    fun `le snooze part tout de suite, et l'ecran se ferme apres l'au revoir`() {
        screen.onNodeWithContentDescription("Snooze", substring = true).performClick()
        assertEquals(listOf(RingService.ACTION_SNOOZE), sent)
        ringing = false
        later(1500)
        assertFalse("fermé avant la fin de l'au revoir", closed)

        later(Farewell.SNOOZE_MS)
        assertTrue(closed)
    }

    @Test
    fun `l'arret part tout de suite, et l'ecran se ferme une fois le bras repose`() {
        screen.onNodeWithContentDescription("Arrêter le réveil").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(RingService.ACTION_DISMISS), sent)
        ringing = false
        later(300)
        assertFalse("fermé avant que le bras soit reposé", closed)

        later(Farewell.STOP_MS)
        assertTrue(closed)
    }

    @Test
    fun `toucher l'ecran pendant le bonjour le ferme tout de suite`() {
        screen.onNodeWithContentDescription("Arrêter le réveil").performSemanticsAction(SemanticsActions.OnClick)
        ringing = false
        later(2000)
        assertFalse(closed)

        screen.onNodeWithContentDescription("Fermer").performClick()
        assertTrue(closed)
    }

    @Test
    fun `un snooze refuse rend l'ecran de sonnerie`() {
        screen.onNodeWithContentDescription("Snooze", substring = true).performClick()
        later(Farewell.SNOOZE_MS + 500)

        assertFalse(closed)
        screen.onNodeWithContentDescription("Arrêter le réveil").assertExists()
    }

    @Test
    fun `un deuxieme choix pendant l'au revoir est ignore`() {
        screen.onNodeWithContentDescription("Snooze", substring = true).performClick()
        later(100)
        screen.onNodeWithContentDescription("Arrêter le réveil").performSemanticsAction(SemanticsActions.OnClick)
        later(1500)

        assertEquals(listOf(RingService.ACTION_SNOOZE), sent)
    }

    @Test
    fun `une sonnerie arretee ailleurs ferme l'ecran sans au revoir`() {
        ringing = false
        later(100)

        assertTrue(closed)
    }
}
