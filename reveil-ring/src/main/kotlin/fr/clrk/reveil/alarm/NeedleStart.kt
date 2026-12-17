package fr.clrk.reveil.alarm

import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The very first sound of a ring starts when the needle touches the record on the ringing screen (see
 * [RingDisplay.landing]): the player gets ready silently, then plays. Every later sound plays at once.
 */
internal class NeedleStart(private val scope: CoroutineScope, private val display: () -> RingDisplay) {
    /** The needle has been sent down onto the record: sounds no longer wait for it. */
    private var landed = false

    /** Plays the prepared [player]: at once after the first sound; the first one waits to be [ready]. */
    fun play(player: Player) {
        if (landed) player.play() else player.playWhenReady = false
    }

    /** The [player] is ready: the needle goes down, and the first sound starts when it touches. */
    fun ready(player: Player) {
        if (landed) return
        landed = true
        val wait = display().landing()
        scope.launch {
            delay(wait)
            player.play()
        }
    }

    /** A sound rings outside the player (the last resort): the needle goes down without waiting for it. */
    fun outside() {
        if (landed) return
        landed = true
        display().landing()
    }
}
