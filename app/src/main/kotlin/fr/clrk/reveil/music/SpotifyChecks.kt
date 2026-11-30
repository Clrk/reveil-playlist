package fr.clrk.reveil.music

import android.content.Context
import fr.clrk.reveil.app
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SpotifyReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The check of Spotify titles on YouTube Music, as the screens follow it.
 * It runs with the download started when a Spotify playlist is chosen, then with each evening download (new titles only).
 */
object SpotifyChecks {
    private val live = MutableStateFlow<Map<String, SpotifyReport>>(emptyMap())
    val reports: StateFlow<Map<String, SpotifyReport>> = live

    /** Called by the playlist reader after each title. */
    fun publish(playlist: PlaylistId, report: SpotifyReport) {
        live.value = live.value + (playlist.value to report)
    }

    /** The latest report: live while a check runs, else the one kept on the phone. */
    fun report(context: Context, playlist: PlaylistId, live: Map<String, SpotifyReport>): SpotifyReport? =
        live[playlist.value] ?: context.app.spotifyTitles.report(playlist).takeIf { it.total > 0 }
}
