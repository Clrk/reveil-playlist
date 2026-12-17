package fr.clrk.reveil.display

/** The choice that ends a ring on the ringing screen. */
enum class Goodbye { STOP, SNOOZE }

/**
 * What the ringing screen shows once the sleeper has chosen; shares go from 0 to 1.
 * [buttons] snooze and stop still shown; [details] date and weather still shown; [glide] the time moved down to
 * its farewell place; [dusk] the morning light gone back to night; [dawn] the light gone on to full day;
 * [nextTime] the next ring time faded in over the current one; [words] the farewell words shown; [forecast] the
 * day's weather, large, faded in over the time and the greeting; [wish] the wish faded in over the weather;
 * [black] the screen gone dark; [arm] the tonearm, lifted and brought back to its rest; [speed] the record's
 * share of 33⅓ rpm as it winds down.
 */
data class FarewellStage(
    val buttons: Float,
    val details: Float = 1f,
    val glide: Float = 0f,
    val dusk: Float = 0f,
    val dawn: Float = 0f,
    val nextTime: Float = 0f,
    val words: Float = 0f,
    val forecast: Float = 0f,
    val wish: Float = 0f,
    val black: Float = 0f,
    val arm: ArmPose,
    val speed: Float,
) {
    /**
     * How much of the current time is still shown. The next ring time fades in over it; the weather and the
     * wish do not look like it, so it is gone before they come.
     */
    val time: Float get() = (1f - nextTime) * leaving(forecast) * leaving(wish)

    /** How much of the large weather has come, once the time is gone. */
    val weather: Float get() = arriving(forecast)

    /** How much of the large weather is left as the wish comes. */
    val weatherLeft: Float get() = leaving(wish)

    /** How much of the wish is shown, once the weather is gone. */
    val wished: Float get() = arriving(wish)

    /** One thing fades out over the first half of a change, the next fades in over the second half. */
    private fun leaving(change: Float) = (1f - 2f * change).coerceAtLeast(0f)
    private fun arriving(change: Float) = (2f * change - 1f).coerceAtLeast(0f)
}

/**
 * The ring ends as a record does: the arm lifts at once, the music is cut, the record winds down. Then the time
 * glides down the dark wall and each thing fades into the next, in place. After a stop the day goes on rising:
 * a greeting under the time, the day's weather where they were, a wish, and the screen closes. After a snooze the room goes
 * back to sleep: the sun goes back down and the next ring time takes the place of the clock.
 */
object Farewell {
    /** How long each farewell plays before the screen closes. */
    const val STOP_MS = 9000L
    const val SNOOZE_MS = 4000L

    private const val FADE_MS = 350f
    private const val ARM_MS = 1200f
    private const val BRAKE_MS = 1200f
    private const val GLIDE_END_MS = 2000f
    private const val DUSK_START_MS = 400f
    private const val DUSK_END_MS = 2600f
    private const val DAWN_START_MS = 600f
    private const val DAWN_END_MS = 4200f
    private const val SWAP_START_MS = 900f
    private const val SWAP_END_MS = 1500f
    private const val WORDS_START_MS = 1700f
    private const val WORDS_END_MS = 2400f
    private const val FORECAST_START_MS = 3000f
    private const val FORECAST_END_MS = 4000f
    private const val WISH_START_MS = 6000f
    private const val WISH_END_MS = 7200f
    private const val STOP_BLACK_MS = 8200f
    private const val SNOOZE_BLACK_MS = 3600f

    /** Without a [forecast] to show, the stop farewell goes straight from the greeting to the wish. */
    fun lasts(goodbye: Goodbye, forecast: Boolean = true): Long = when {
        goodbye == Goodbye.SNOOZE -> SNOOZE_MS
        forecast -> STOP_MS
        else -> STOP_MS - (WISH_START_MS - FORECAST_START_MS).toLong()
    }

    fun at(goodbye: Goodbye, ms: Long, forecast: Boolean = true): FarewellStage =
        if (goodbye == Goodbye.STOP) stop(ms.toFloat(), forecast) else snooze(ms.toFloat())

    /**
     * The moment of the morning light to show, in ms, [elapsedMs] after the ring started on a light that takes
     * [rampSeconds] to rise: a farewell plays the sunrise backwards as [dusk] goes from 0 to 1, or on to full
     * day as [dawn] does.
     */
    fun lightMs(elapsedMs: Long, rampSeconds: Int, dusk: Float, dawn: Float = 0f): Long {
        val day = rampSeconds * MS_PER_SECOND
        val risen = elapsedMs.coerceIn(0, day)
        return (risen * (1f - dusk) + (day - risen) * dawn).toLong()
    }

    private fun stop(ms: Float, forecast: Boolean): FarewellStage {
        val gone = smoothStep(0f, FADE_MS, ms)
        val late = if (forecast || ms < FORECAST_START_MS) ms else ms + WISH_START_MS - FORECAST_START_MS
        return FarewellStage(
            buttons = 1f - gone,
            details = 1f - gone,
            glide = smoothStep(FADE_MS, GLIDE_END_MS, ms),
            dawn = smoothStep(DAWN_START_MS, DAWN_END_MS, ms),
            words = smoothStep(WORDS_START_MS, WORDS_END_MS, ms),
            forecast = if (forecast) smoothStep(FORECAST_START_MS, FORECAST_END_MS, ms) else 0f,
            wish = smoothStep(WISH_START_MS, WISH_END_MS, late),
            black = smoothStep(STOP_BLACK_MS, STOP_MS.toFloat(), late),
            arm = Tonearm.pose(ms / ARM_MS),
            speed = 1f - (ms / BRAKE_MS).coerceIn(0f, 1f),
        )
    }

    private fun snooze(ms: Float): FarewellStage {
        val gone = smoothStep(0f, FADE_MS, ms)
        return FarewellStage(
            buttons = 1f - gone,
            details = 1f - gone,
            glide = smoothStep(FADE_MS, GLIDE_END_MS, ms),
            dusk = smoothStep(DUSK_START_MS, DUSK_END_MS, ms),
            nextTime = smoothStep(SWAP_START_MS, SWAP_END_MS, ms),
            words = smoothStep(WORDS_START_MS, WORDS_END_MS, ms),
            black = smoothStep(SNOOZE_BLACK_MS, SNOOZE_MS.toFloat(), ms),
            arm = Tonearm.pose(ms / ARM_MS),
            speed = 1f - (ms / BRAKE_MS).coerceIn(0f, 1f),
        )
    }

    private const val MS_PER_SECOND = 1000L
}
