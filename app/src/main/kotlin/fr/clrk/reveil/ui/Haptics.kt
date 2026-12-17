package fr.clrk.reveil.ui

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * The few vibrations of the ringing screen: few and clear, so each one means something to a hand that is not
 * looked at. They follow the phone's touch feedback setting.
 */
internal class Haptics(private val view: View) {
    /** « I have you »: the finger took the stop thumb, or landed on the record. */
    fun held() = play(HapticFeedbackConstants.VIRTUAL_KEY)

    /** The snooze was taken. */
    fun tapped() = play(HapticFeedbackConstants.VIRTUAL_KEY)

    /** The stop thumb went far enough: letting go now stops the ring. The strongest of all. */
    fun armed() = play(HapticFeedbackConstants.LONG_PRESS)

    /** The stop thumb was brought back: letting go no longer stops the ring. */
    fun disarmed() = play(HapticFeedbackConstants.CLOCK_TICK)

    private fun play(effect: Int) {
        view.performHapticFeedback(effect)
    }
}

@Composable
internal fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
