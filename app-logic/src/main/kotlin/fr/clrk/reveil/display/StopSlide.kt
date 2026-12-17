package fr.clrk.reveil.display

/**
 * Sliding to stop: the thumb arms the stop when it gets near the end of its track, and only an armed thumb let
 * go stops the ring. A short flick or a slide left halfway is most often a sleepy hand that meant to snooze.
 * A thumb brought back disarms it, a little lower than it was armed, so a finger resting on the edge does not
 * arm and disarm it over and over.
 */
object StopSlide {
    /** Share of the track that arms the stop. */
    const val STOP_AT = 0.85f

    /** Share of the track under which a thumb brought back disarms it. */
    const val BACK_AT = 0.75f

    /** Whether the stop is armed at [progress], knowing whether it [was]. */
    fun armed(was: Boolean, progress: Float): Boolean = progress >= if (was) BACK_AT else STOP_AT
}
