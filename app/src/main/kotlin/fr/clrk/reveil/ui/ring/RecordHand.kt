package fr.clrk.reveil.ui.ring

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import fr.clrk.reveil.display.Platter

/**
 * Prototype: the finger on the record. The touch tells it how far the finger turned the record; the deck takes
 * that on every frame and tells back, through [music], the music speed that goes with the record.
 */
class RecordHand(val music: (Float) -> Unit) {
    private var held = false
    private var turned: Float? = null

    fun grab() {
        held = true
        turned = turned ?: 0f
    }

    fun turn(degrees: Float) {
        turned = (turned ?: 0f) + degrees
    }

    fun release() {
        held = false
    }

    /** Degrees the finger turned the record since the last call; null when no finger is on it. */
    fun take(): Float? = turned.also { turned = if (held) 0f else null }
}

/** The hand lives as long as the screen; a screen that goes away leaves the music at its normal speed. */
@Composable
fun rememberRecordHand(music: (Float) -> Unit): RecordHand {
    val hand = remember(music) { RecordHand(music) }
    DisposableEffect(hand) { onDispose { music(1f) } }
    return hand
}

/**
 * A finger put down on the record of [MorningScene] holds it and turns it; a touch anywhere else is left alone.
 * It only ever reaches [hand]: it can neither stop nor snooze the ring.
 */
fun Modifier.recordTouch(hand: RecordHand): Modifier = pointerInput(hand) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val start = plate(down.position, size)
        if (!RECORD.holds(start.x, start.y)) return@awaitEachGesture
        var angle = RECORD.angleOf(start.x, start.y)
        hand.grab()
        try {
            drag(down.id) { change ->
                val at = plate(change.position, size)
                val next = RECORD.angleOf(at.x, at.y)
                hand.turn(Platter.turn(angle, next))
                angle = next
                change.consume()
            }
        } finally {
            hand.release()
        }
    }
}

/** A point of the screen, in the coordinates of the plate pictures (see [MorningScene]). */
private fun plate(point: Offset, size: IntSize): Offset {
    val scale = size.height / PLATE_H
    return Offset((point.x - (size.width / 2f - FOCUS_X * scale)) / scale, point.y / scale)
}
