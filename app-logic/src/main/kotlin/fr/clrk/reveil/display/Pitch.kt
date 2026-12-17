package fr.clrk.reveil.display

import kotlin.math.abs
import kotlin.math.exp

/**
 * A hand on the record (prototype). [speed] is a share of 33⅓ rpm: 1 untouched, 0 held still, below 0 pushed
 * backwards. The one speed drives both the picture and the music.
 */
data class Pitch(val speed: Float = 1f) {
    /** Speed and pitch of the music, together as on a real record: never backwards, never stopped. */
    val music: Float get() = speed.coerceIn(SLOWEST, FASTEST)

    /** [ms] later, under a finger that turned the record by [degrees] meanwhile (0 = held still). */
    fun held(degrees: Float, ms: Long): Pitch {
        val finger = degrees / (ms.coerceAtLeast(1) * Turntable.DEGREES_PER_MS)
        return toward(finger.coerceIn(-HARDEST_PUSH, HARDEST_PUSH), ms, GRIP_MS)
    }

    /** [ms] later with no finger on it: the motor brings the record back to full speed, with inertia. */
    fun free(ms: Long): Pitch {
        val next = toward(1f, ms, INERTIA_MS)
        return if (abs(next.speed - 1f) < SETTLED) Pitch() else next
    }

    private fun toward(target: Float, ms: Long, inertiaMs: Float) =
        Pitch(speed + (target - speed) * (1f - exp(-ms / inertiaMs)))

    companion object {
        /** Slowest and fastest music, as shares of its normal speed. */
        const val SLOWEST = 0.25f
        const val FASTEST = 2f

        /** Fastest the finger can drive the record, either way. */
        private const val HARDEST_PUSH = 3f

        /** Time for the record to take about two thirds of the finger's speed: its grip. */
        private const val GRIP_MS = 120f

        /** Time for the released record to come about two thirds of the way back to 33⅓ rpm. */
        private const val INERTIA_MS = 700f
        private const val SETTLED = 0.01f
    }
}
