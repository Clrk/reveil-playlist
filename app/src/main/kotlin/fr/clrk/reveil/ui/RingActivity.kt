package fr.clrk.reveil.ui

import android.media.AudioManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import fr.clrk.reveil.ui.ring.rememberRingSounds
import fr.clrk.reveil.ui.ring.ClockFarewell
import fr.clrk.reveil.ui.ring.RingSounds
import fr.clrk.reveil.display.Farewell
import fr.clrk.reveil.display.LightStage
import fr.clrk.reveil.display.FarewellStage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.clrk.reveil.alarm.RingPitch
import fr.clrk.reveil.alarm.RingService
import fr.clrk.reveil.alarm.RingState
import fr.clrk.reveil.display.DayWeather
import fr.clrk.reveil.display.Goodbye
import fr.clrk.reveil.display.Greeting
import fr.clrk.reveil.display.MorningLight
import fr.clrk.reveil.display.SleeveSpot
import fr.clrk.reveil.display.Tonearm
import fr.clrk.reveil.ui.ring.MorningScene
import fr.clrk.reveil.ui.ring.RingClock
import fr.clrk.reveil.ui.ring.SceneState
import fr.clrk.reveil.ui.ring.SnoozeButton
import fr.clrk.reveil.ui.ring.recordTouch
import fr.clrk.reveil.ui.ring.rememberDeck
import fr.clrk.reveil.ui.ring.rememberRecordHand
import fr.clrk.reveil.ui.ring.rememberElapsed
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/** Full-screen ringing screen, shown above the lock screen. Always dark: it is read with sleepy eyes. */
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The phone's sleep delay would darken the screen while the music still plays; the flag goes with the screen.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // The music plays on the alarm stream: the volume keys must turn that one, not the media volume.
        volumeControlStream = AudioManager.STREAM_ALARM
        setContent {
            val ui by RingState.ui.collectAsStateWithLifecycle()
            // The screen outlives the ring by the time of its farewell: it keeps showing the last ring.
            val last = remember { arrayOfNulls<RingState.Ui>(1) }
            ui?.let { last[0] = it }
            val shown = ui ?: last[0]
            LaunchedEffect(shown) { if (shown == null) finishAndRemoveTask() }
            shown?.let {
                val door = RingDoor(::send, ui != null, ::finishAndRemoveTask)
                RingScreen(it, pitch = RingPitch::ask, sounds = rememberRingSounds(), door = door)
            }
        }
    }

    /** The screen closes once the service has really stopped ringing (the state goes null) and the farewell is over. */
    private fun send(action: String) {
        RingService.send(this, action)
    }
}

internal val RingColors = darkColorScheme(
    background = Night.BG,
    surface = Night.BG,
    onSurface = Night.CREAM,
    primary = Night.EMBER,
    onPrimary = Night.ON_EMBER,
)

/**
 * The room wakes up with the music: the light rises over the volume ramp, the record spins with the track cover
 * as label once the tonearm has landed on it. A finger on the record slows or speeds it, and [pitch] gets the
 * music speed that goes with it. Stopping or snoozing plays a farewell before the screen closes (see [RingExit]).
 * [elapsed] fixes the light and [leaving] a moment of a farewell, for screenshots; null follows the clock.
 * [sounds] are the small noises of the turntable; screenshots have none. [press] puts a finger on the record
 * for screenshots, in plate coordinates.
 */
@Composable
internal fun RingScreen(
    ui: RingState.Ui,
    now: LocalTime = LocalTime.now(),
    today: LocalDate = LocalDate.now(),
    elapsed: Duration? = null,
    sleeve: SleeveSpot = remember(ui.startedAt) { SleeveSpot.forMorning(ui.startedAt) },
    pitch: (Float) -> Unit = {},
    leaving: RingLeaving? = null,
    sounds: RingSounds? = null,
    press: Offset? = null,
    door: RingDoor,
) {
    val time = elapsed ?: rememberElapsed(ui.startedAt)
    val haptics = rememberHaptics()
    val exit = rememberRingExit(leaving, door)
    val hand = rememberRecordHand(pitch) { haptics.held(); sounds?.finger() }
    val stage = exit.stage
    val light = lightAt(ui, time.toMillis(), stage)
    MaterialTheme(colorScheme = RingColors) {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                val deck = rememberDeck(ui, time.toMillis(), fixed = elapsed != null, hand, stage)
                val sky = DayWeather.sceneOf(ui.weather)
                val seconds = time.toMillis() / MS_PER_SECOND
                val scene = SceneState(light, sky, deck.cover, deck.spin, deck.arm, seconds, sleeve, hand.press ?: press)
                MorningScene(scene, Modifier.fillMaxSize().recordTouch(hand))
                Clock(ui, now, today, light.text, exit.leaving)
                NeedleSound(Tonearm.plays(deck.arm), sounds)
                Controls(ui, haptics, exit, door)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = stage?.black ?: 0f)).closesEarly(exit, door))
            }
        }
    }
}

/** The morning light [ms] after the ring started; a farewell [stage] takes it back to night or on to full day. */
private fun lightAt(ui: RingState.Ui, ms: Long, stage: FarewellStage?): LightStage {
    val lightMs = Farewell.lightMs(ms, ui.rampSeconds, stage?.dusk ?: 0f, stage?.dawn ?: 0f)
    return MorningLight(ui.rampSeconds).at(Duration.ofMillis(lightMs))
}

/** The needle makes its small noise each time it touches the record or leaves it, whatever moved the arm. */
@Composable
private fun NeedleSound(playing: Boolean, sounds: RingSounds?) {
    var known by remember { mutableStateOf(playing) }
    LaunchedEffect(playing) {
        if (playing != known) sounds?.needle()
        known = playing
    }
}

/** The clock at the top; a farewell brings it down the dark wall, readable whatever the light. */
@Composable
private fun BoxScope.Clock(ui: RingState.Ui, now: LocalTime, today: LocalDate, lit: Float, leaving: RingLeaving?) {
    val stage = leaving?.stage
    val readable = lit + (1f - lit) * (1f - (stage?.details ?: 1f))
    val top = Modifier.align(Alignment.TopCenter).systemBarsPadding().padding(top = 48.dp + GLIDE * (stage?.glide ?: 0f)).alpha(readable)
    RingClock(now, today, ui.weather, top, leaving?.let { ClockFarewell(it.next, it.stage, greeting(it, now)) })
}

/** A stop ends on a greeting, by the hour; a snooze on « À tout à l'heure ». */
private fun greeting(leaving: RingLeaving, now: LocalTime) = Greeting.at(now.hour).takeIf { leaving.goodbye == Goodbye.STOP }

/** Snooze and stop at the bottom; they leave as soon as a choice is made. */
@Composable
private fun BoxScope.Controls(ui: RingState.Ui, haptics: Haptics, exit: RingExit, door: RingDoor) {
    val shown = exit.stage?.buttons ?: 1f
    if (shown <= 0f) return
    Column(Modifier.align(Alignment.BottomCenter).systemBarsPadding().padding(24.dp).reveal(2).alpha(shown)) {
        ui.snooze?.let { SnoozeButton(it) { haptics.tapped(); exit.snooze(door, ui.snoozeMinutes) } }
        Spacer(Modifier.height(16.dp))
        SlideToStop(haptics) { exit.stop(door, ui.weather != null) }
    }
}

/** How far down the time glides in a farewell: onto the dark wall, above the sleeve. */
private val GLIDE = 150.dp
private const val MS_PER_SECOND = 1000f
