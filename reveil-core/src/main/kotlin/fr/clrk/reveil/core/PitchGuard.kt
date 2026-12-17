package fr.clrk.reveil.core

import kotlin.math.abs

/**
 * Stands between the ringing screen, which asks for a music speed (a hand on the record), and the player.
 * The ring must go on whatever the screen does: a wild speed is brought back to what the player takes, and a
 * screen that stops asking (closed, frozen, dead) gives the music its normal speed back.
 */
class PitchGuard {
    private var asked = NORMAL
    private var askedAtMs = Long.MIN_VALUE / 2
    private var applied = NORMAL

    fun ask(speed: Float, nowMs: Long) {
        asked = if (speed.isNaN()) NORMAL else speed.coerceIn(SLOWEST, FASTEST)
        askedAtMs = nowMs
    }

    /** The speed to give the player now, null when it already has it (or close enough not to be heard). */
    fun next(nowMs: Long): Float? {
        val wanted = if (nowMs - askedAtMs > SILENT_MS) NORMAL else asked
        if (!differs(wanted)) return null
        applied = wanted
        return wanted
    }

    private fun differs(wanted: Float) = wanted != applied && (wanted == NORMAL || abs(wanted - applied) >= STEP)

    companion object {
        private const val NORMAL = 1f

        /** What Media3's audio sink accepts (DefaultAudioSink.MIN_PLAYBACK_SPEED and MAX_PLAYBACK_SPEED, 1.8.0). */
        private const val SLOWEST = 0.1f
        private const val FASTEST = 8f

        /** A screen silent for this long no longer drives the music. */
        private const val SILENT_MS = 400L

        /** Smallest change worth sending to the player. */
        private const val STEP = 0.02f
    }
}
