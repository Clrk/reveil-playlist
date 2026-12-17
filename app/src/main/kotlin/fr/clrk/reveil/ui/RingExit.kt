package fr.clrk.reveil.ui

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import fr.clrk.reveil.alarm.RingService
import fr.clrk.reveil.display.Farewell
import fr.clrk.reveil.display.FarewellStage
import fr.clrk.reveil.display.Goodbye
import java.time.LocalTime

/** The choice made on the ringing screen, the [next] ring time when snoozed, and the [ms] since. */
internal data class RingLeaving(
    val goodbye: Goodbye,
    val next: LocalTime = LocalTime.MIDNIGHT,
    val ms: Long = 0,
    val forecast: Boolean = true,
) {
    val stage: FarewellStage get() = Farewell.at(goodbye, ms, forecast)
    val lasts: Long get() = Farewell.lasts(goodbye, forecast)

    /** Once the record has stopped, the stop farewell is only a greeting: it can be closed early. */
    val skippable: Boolean get() = goodbye == Goodbye.STOP && stage.speed == 0f
}

/**
 * The ringing screen's way out: [send] asks the service, [ringing] tells whether it still rings, [close]
 * closes the screen.
 */
internal class RingDoor(val send: (String) -> Unit, val ringing: Boolean = true, val close: () -> Unit = {})

/**
 * Stop or snooze, then the farewell that goes with it (see [Farewell]). The screen outlives the ring by the
 * time of the farewell; a second choice during a farewell is ignored.
 */
internal class RingExit(initial: RingLeaving?) {
    var leaving by mutableStateOf(initial)
        private set
    val stage: FarewellStage? get() = leaving?.stage

    /**
     * The stop is asked at once: it must never be lost. The needle leaves the record, the music is cut. The
     * farewell shows the day's weather when there is a [forecast].
     */
    fun stop(door: RingDoor, forecast: Boolean) {
        if (leaving != null) return
        door.send(RingService.ACTION_DISMISS)
        leaving = RingLeaving(Goodbye.STOP, forecast = forecast)
    }

    /** Asked at once, like the stop: the needle leaves the record, the music is cut, the room goes back to sleep. */
    fun snooze(door: RingDoor, minutes: Int) {
        if (leaving != null) return
        door.send(RingService.ACTION_SNOOZE)
        leaving = RingLeaving(Goodbye.SNOOZE, LocalTime.now().plusMinutes(minutes.toLong()))
    }

    /** Plays the farewell frame by frame to its end. */
    suspend fun play() {
        val start = withFrameMillis { it }
        var ms = 0L
        while (ms < (leaving?.lasts ?: 0)) {
            ms = withFrameMillis { it } - start
            leaving = leaving?.copy(ms = ms)
        }
    }

    /** The whole farewell, then the screen closes; [door] is read late, to know whether the ring really ended. */
    suspend fun leave(door: () -> RingDoor) {
        play()
        if (door().ringing) back() else door().close()
    }

    /** A farewell that ended on a ring still going (the snooze was refused) gives the screen back. */
    fun back() {
        leaving = null
    }
}

/** [fixed] shows one moment of a farewell, for screenshots; null plays the farewells for real. */
@Composable
internal fun rememberRingExit(fixed: RingLeaving?, door: RingDoor): RingExit {
    val exit = remember { RingExit(fixed) }
    val current by rememberUpdatedState(door)
    val goodbye = exit.leaving?.goodbye
    if (fixed != null) return exit
    // The ring ended without a choice made here (notification, time limit): nothing to play.
    LaunchedEffect(door.ringing) { if (!door.ringing && exit.leaving == null) current.close() }
    LaunchedEffect(goodbye) { if (goodbye != null) exit.leave { current } }
    return exit
}

/** A touch anywhere closes a farewell that can be closed early; it closes by itself anyway. */
internal fun Modifier.closesEarly(exit: RingExit, door: RingDoor): Modifier {
    if (exit.leaving?.skippable != true) return this
    return clickable(interactionSource = null, indication = null, onClickLabel = "Fermer", role = Role.Button, onClick = door.close)
        .semantics { contentDescription = "Fermer" }
}
