package fr.clrk.reveil.music

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import fr.clrk.reveil.app
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SpotifyReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * The check of Spotify titles on YouTube Music, as the screens follow it.
 * It runs once a Spotify playlist is chosen, then with each evening download (new titles only).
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

    /** Checks the titles of a newly chosen Spotify playlist, in the background, as soon as there is network. */
    fun start(context: Context, playlist: PlaylistId) {
        val request = OneTimeWorkRequestBuilder<SpotifyCheckWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf(SpotifyCheckWorker.KEY_PLAYLIST to playlist.value))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("spotify-${playlist.value}", ExistingWorkPolicy.KEEP, request)
    }
}

/** Reads the playlist, which checks its titles not yet checked; a failure is retried later. */
class SpotifyCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val playlist = PlaylistId(inputData.getString(KEY_PLAYLIST) ?: return@withContext Result.failure())
        runCatching { applicationContext.app.playlists.tracks(playlist) }.fold({ Result.success() }, { Result.retry() })
    }

    companion object {
        const val KEY_PLAYLIST = "playlist"
    }
}
