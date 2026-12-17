package fr.clrk.reveil.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import fr.clrk.reveil.display.StopSlide
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val TRACK_HEIGHT = 64.dp
private val THUMB = 56.dp
private const val ARM_MS = 280
private const val SWELL = 0.1f

/**
 * Stopping takes a deliberate swipe, so a half-asleep tap can only snooze. TalkBack users get a plain action.
 * The thumb answers the finger that takes it with a small vibration. Near the end of the track the stop is
 * armed (see [StopSlide]): a clear vibration and the words say that letting go now stops the ring. Brought
 * back, it is disarmed. [start] puts the thumb at a share of its track, for screenshots.
 */
@Composable
internal fun SlideToStop(haptics: Haptics, start: Float = 0f, onStop: () -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(TRACK_HEIGHT)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f), CircleShape)
            .semantics {
                role = Role.Button
                contentDescription = "Arrêter le réveil"
                onClick("Arrêter") { onStop(); true }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val max = with(LocalDensity.current) { (maxWidth - THUMB - 8.dp).toPx() }
        val slide = remember { Slide(mutableFloatStateOf(start * max), mutableStateOf(StopSlide.armed(false, start)), max) }
        val armed by animateFloatAsState(if (slide.armed.value) 1f else 0f, tween(ARM_MS), label = "armed")
        StopWords(armed, Modifier.align(Alignment.Center))
        Thumb(slide, armed, haptics, onStop)
    }
}

/**
 * « Arrêter → » becomes « Lâchez pour arrêter » as the stop gets [armed], from 0 to 1: the word stays, the
 * new ones open in front of it and push it along, the arrow closes behind it.
 */
@Composable
internal fun StopWords(armed: Float, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.titleMedium
    Row(modifier.clearAndSetSemantics { }) {
        Text("Lâchez pour ", Modifier.grow(armed), style = style, maxLines = 1, softWrap = false)
        Text("A", Modifier.grow(1f - armed), style = style)
        Text("a", Modifier.grow(armed), style = style)
        Text("rrêter", style = style)
        Text("  →", Modifier.grow(1f - armed), style = style, maxLines = 1, softWrap = false)
    }
}

/** Takes [share] of its width, so its neighbours slide apart as it appears. */
private fun Modifier.grow(share: Float) = clipToBounds().layout { measurable, constraints ->
    val placed = measurable.measure(constraints)
    layout((placed.width * share).toInt(), placed.height) { placed.place(0, 0) }
}.alpha(share)

/** Where the thumb is on a track [max] px long, and whether the stop is armed. */
private class Slide(val position: MutableFloatState, val armed: MutableState<Boolean>, val max: Float) {
    /** Follows the finger; the hand feels the stop being armed, and disarmed. */
    fun move(delta: Float, haptics: Haptics) {
        position.floatValue = (position.floatValue + delta).coerceIn(0f, max)
        val now = StopSlide.armed(armed.value, position.floatValue / max)
        if (now == armed.value) return
        armed.value = now
        if (now) haptics.armed() else haptics.disarmed()
    }
}

/**
 * The thumb follows the finger synchronously, so the release decision reads where the finger really is.
 * It swells a little as the stop gets [armed]. Let go armed, it finishes on its own and stops; otherwise it
 * slides back, however fast it was flicked.
 */
@Composable
private fun Thumb(slide: Slide, armed: Float, haptics: Haptics, onStop: () -> Unit) {
    val scope = rememberCoroutineScope()
    val settling = remember { mutableStateOf<Job?>(null) }
    val position = slide.position
    Box(
        Modifier.padding(4.dp).offset { IntOffset(position.floatValue.roundToInt(), 0) }.size(THUMB)
            .graphicsLayer { scaleX = 1f + SWELL * armed; scaleY = scaleX }
            .background(MaterialTheme.colorScheme.primary, CircleShape)
            .pointerInput(haptics) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); haptics.held() } }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> slide.move(delta, haptics) },
                onDragStarted = { settling.value?.cancel() },
                onDragStopped = {
                    // The stop is asked at once, before any animation a new touch could cancel: it must never be lost.
                    val stop = slide.armed.value
                    if (stop) onStop()
                    settling.value = scope.launch {
                        animate(position.floatValue, if (stop) slide.max else 0f) { value, _ -> position.floatValue = value }
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) { }
}
