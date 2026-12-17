package fr.clrk.reveil.ui.ring

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fr.clrk.reveil.R

/**
 * The small noises of the turntable, played with the alarm so they follow its volume.
 * Both are real recordings from Freesound, in the public domain (CC0): `aiguille` is the start of « Vinyl
 * Needle Drop 01 » by Stratocube (freesound.org/s/456281), `doigt` is « vinyl record stop, lift needle 08 »
 * by TRP (freesound.org/s/575239).
 */
internal class RingSounds(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(ALARM).build()
    private val finger = pool.load(context, R.raw.doigt, 1)
    private val needle = pool.load(context, R.raw.aiguille, 1)

    /** A finger lands on the record. */
    fun finger() = play(finger)

    /** The needle touches the record, or leaves it. */
    fun needle() = play(needle)

    fun release() = pool.release()

    private fun play(sound: Int) {
        pool.play(sound, VOLUME, VOLUME, 1, 0, 1f)
    }

    private companion object {
        /** Barely there: a hint under the music, not an effect on top of it. */
        const val VOLUME = 0.12f
        val ALARM: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}

/** The sounds of one ringing screen, let go with it. */
@Composable
internal fun rememberRingSounds(): RingSounds {
    val context = LocalContext.current.applicationContext
    val sounds = remember(context) { RingSounds(context) }
    DisposableEffect(sounds) { onDispose { sounds.release() } }
    return sounds
}
