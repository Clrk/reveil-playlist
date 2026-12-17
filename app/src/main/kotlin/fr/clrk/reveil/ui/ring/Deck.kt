package fr.clrk.reveil.ui.ring

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import coil3.compose.rememberAsyncImagePainter
import fr.clrk.reveil.alarm.RingState
import fr.clrk.reveil.display.ArmPose
import fr.clrk.reveil.display.FarewellStage
import fr.clrk.reveil.display.Pitch
import fr.clrk.reveil.display.SleeveText
import fr.clrk.reveil.display.Tonearm
import fr.clrk.reveil.display.Turntable

/** What the turntable shows at one moment: the cover on the record, the record angle and the arm. */
data class Deck(val cover: Label, val spin: Float, val arm: ArmPose)

/**
 * The turntable at [ms] since the ring started: the arm comes onto the record, rides it, and changes records
 * between tracks. A [fixed] time (screenshots) computes the angle directly; otherwise the record turns frame
 * by frame, so speed changes never make it jump, and follows the [hand] on it; the music speed that goes with
 * the record is told to [hand] on every frame. A [farewell] takes over the arm and winds the record down.
 * At the start the needle touches when the music starts ([RingState.Ui.landedMs]).
 */
@Composable
fun rememberDeck(ui: RingState.Ui, ms: Long, fixed: Boolean, hand: RecordHand, farewell: FarewellStage?): Deck {
    val change = ui.change?.takeIf { ms >= it.endedMs }
    // The arm waits over the record until the music is ready: the start lives on its own clock.
    val start = Tonearm.startClock(ms, ui.landedMs)
    val speed = change?.speed(ms) ?: Turntable.speed(start)
    val spin = if (fixed) Turntable.angle(start) else rememberSpin(speed, farewell, hand)
    val riding = riding(change?.arm(ms), start, spin, speed)
    return Deck(rememberLabel(ui, change?.newCover(ms) ?: 1f), spin, farewell?.arm ?: riding)
}

/** The track cover as record label, [blend] of the way down onto the previous one. */
@Composable
private fun rememberLabel(ui: RingState.Ui, blend: Float): Label {
    val cover = rememberAsyncImagePainter(ui.cover).takeIf { ui.cover != null }
    val previous = rememberAsyncImagePainter(ui.previousCover).takeIf { ui.previousCover != null }
    return Label(cover, previous, blend, SleeveText.of(ui.trackTitle, ui.album, ui.playlistTitle))
}

/** The arm on the record: [changing] records when a track ends, else coming onto it at the [start]. */
private fun riding(changing: ArmPose?, start: Long, spin: Float, speed: Float) =
    (changing ?: Tonearm.start(start)).copy(bob = Tonearm.bob(spin, speed))

/** A [farewell] leaves the record a share of its speed. It only slows the picture: by then the needle is up. */
@Composable
private fun rememberSpin(speed: Float, farewell: FarewellStage?, hand: RecordHand): Float {
    val brake = farewell?.speed ?: 1f
    val current by rememberUpdatedState(speed * brake)
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(hand) {
        var last = withFrameMillis { it }
        var pitch = Pitch()
        while (true) {
            withFrameMillis { now ->
                val ms = now - last
                val turned = hand.take()
                pitch = if (turned == null) pitch.free(ms) else pitch.held(turned, ms)
                // Under the finger the record goes where the finger goes; released, the one speed drives it.
                angle = (angle + (turned ?: (Turntable.DEGREES_PER_MS * current * pitch.speed * ms))).mod(Turntable.TURN)
                hand.music(pitch.music)
                last = now
            }
        }
    }
    return angle
}
