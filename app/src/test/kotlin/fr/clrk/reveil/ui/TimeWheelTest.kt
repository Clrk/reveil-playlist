package fr.clrk.reveil.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalTime

/** The newest Android that runs on the Java 17 of the checks. */
private const val SDK = 35

private const val FRAME_MS = 16L

/** The time chosen on the two wheels is the time kept, however the wheels are turned. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [SDK])
class TimeWheelTest {
    @get:Rule
    val screen = createComposeRule()

    private var time by mutableStateOf(LocalTime.of(8, 17))

    private fun show() = screen.setContent { TimeWheel(time, { time = it }) }

    /**
     * Turns the hours wheel (left of the colon) or the minutes one (right of it) by [rows] rows of 74 dp, slowly,
     * so it does not fling.
     */
    private fun turn(minutes: Boolean, rows: Int) {
        screen.onRoot().performTouchInput {
            val side = 75.dp.toPx() * if (minutes) 1 else -1
            val from = Offset(centerX + side, centerY)
            swipe(from, from - Offset(0f, 74.dp.toPx() * rows), durationMillis = 400L * rows)
        }
    }

    @Test
    fun `changer l'heure puis les minutes garde les deux`() {
        show()
        turn(minutes = false, 8)
        screen.waitForIdle()
        turn(minutes = true, 39)
        screen.waitForIdle()

        assertEquals(LocalTime.of(16, 56), time)
    }

    @Test
    fun `enregistrer pendant que la roue finit de tourner garde les minutes affichées`() {
        show()
        screen.mainClock.autoAdvance = false
        screen.onRoot().performTouchInput {
            val from = Offset(centerX + 75.dp.toPx(), centerY)
            swipe(from, from - Offset(0f, 74.dp.toPx() * 3), durationMillis = 60)
        }
        // The flicked wheel still turns: what it shows now is what « Enregistrer » would keep.
        screen.mainClock.advanceTimeBy(FRAME_MS * 4)

        assertNotEquals(17, time.minute)
        assertEquals(8, time.hour)
    }
}
