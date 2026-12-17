package fr.clrk.reveil.alarm

import android.os.SystemClock
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import fr.clrk.reveil.core.PitchGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Prototype: the ringing screen asks for a music speed (a hand on the record), the service follows it.
 * Screen and service share the process, so this is a plain object: no intent per change. All on the main thread.
 */
object RingPitch {
    /** How often the player is given a new speed: each change costs a little, and none is heard faster than this. */
    private const val FOLLOW_MS = 40L

    private var guard = PitchGuard()

    /** Asked on every frame while the screen shows; [speed] is a share of the normal speed, pitch follows. */
    fun ask(speed: Float) = guard.ask(speed, SystemClock.elapsedRealtime())

    /**
     * Gives [player] the asked speed, with the pitch moving along as on a record. The guard brings the speed
     * back to normal when the screen stops asking, so a dead screen never leaves the ring slowed down.
     */
    internal fun CoroutineScope.follow(player: Player) = launch {
        guard = PitchGuard()
        while (isActive) {
            delay(FOLLOW_MS)
            guard.next(SystemClock.elapsedRealtime())?.let { player.playbackParameters = PlaybackParameters(it, it) }
        }
    }
}
