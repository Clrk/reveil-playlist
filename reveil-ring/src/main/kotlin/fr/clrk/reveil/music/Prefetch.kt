package fr.clrk.reveil.music

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import fr.clrk.reveil.core.Alarm
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.PrefetchOutcome
import fr.clrk.reveil.core.PrefetchPolicy
import fr.clrk.reveil.core.PrefetchReport
import fr.clrk.reveil.core.PrefetchResult
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.WakeInfo
import fr.clrk.reveil.alarm.ringHost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** Downloads a rotating handful of tracks the evening before the next alarm. */
class PrefetchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val host = applicationContext.ringHost
        host.beforePrefetch()
        val playlist = PlaylistId(inputData.getString(KEY_PLAYLIST) ?: return@withContext Result.failure())
        val tracks = runCatching { host.playlists.tracks(playlist) }.getOrNull() ?: return@withContext report(null, 0)
        refresh(playlist, TrackCache(applicationContext, playlist), tracks)
    }

    /** Tracks kept too long are renewed like tracks already heard: only once a new one has arrived. */
    private suspend fun refresh(playlist: PlaylistId, cache: TrackCache, tracks: List<Track>): Result {
        val rules = applicationContext.ringHost.library
        cache.retitle(tracks)
        val renew = cache.played() + rules.expired(cache.stored(), Instant.now())
        val plan = PrefetchPolicy.plan(tracks, cache.tracks(), renew, rules.tracks, Random.Default, cache.known())
        val stored = store(plan.download, cache)
        plan.evictAfter(stored).forEach { cache.remove(it.id) }
        rules.overSize(cache.stored()).forEach(cache::remove)
        PrefetchScheduler.covers(applicationContext, playlist.value)
        if (cache.played().size >= tracks.size - rules.tracks) cache.forgetPlayed()
        val report = PrefetchOutcome.of(plan.download.size, stored, byHand)
        if (report.upToDate) cache.remember(tracks)
        return result(report)
    }

    /** Downloads each track, reporting progress; returns how many succeeded. */
    private suspend fun store(tracks: List<Track>, cache: TrackCache): Int = tracks.withIndex().count { (index, track) ->
        setProgress(workDataOf(KEY_DONE to index, KEY_TOTAL to tracks.size))
        runCatching { cache.store(track, applicationContext.ringHost.streams.streamUrl(track)) }.isSuccess
    }

    private val byHand get() = inputData.getBoolean(KEY_NOW, false)

    private fun report(planned: Int?, stored: Int) = result(PrefetchOutcome.of(planned, stored, byHand))

    private fun result(report: PrefetchReport): Result = when (report.result) {
        PrefetchResult.DONE -> Result.success()
        PrefetchResult.RETRY_LATER -> Result.retry()
        PrefetchResult.FAILED -> Result.failure()
    }

    companion object {
        const val KEY_PLAYLIST = "playlist"
        const val KEY_NOW = "now"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
    }
}

/** Fetches missing covers in the background after audio tracks are already ready on the phone. */
class CoverWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val playlist = PlaylistId(inputData.getString(PrefetchWorker.KEY_PLAYLIST) ?: return@withContext Result.failure())
        val cache = TrackCache(applicationContext, playlist)
        cache.covers.storeMissing(cache.tracks())
        Result.success()
    }
}

object PrefetchScheduler {
    private const val WORK = "prefetch"
    private const val WORK_NOW = "prefetch-now"
    private const val WORK_AFTER = "prefetch-after-ring"
    private const val WORK_COVERS = "prefetch-covers-"

    fun reschedule(context: Context, next: Pair<Alarm, ZonedDateTime>?) {
        val playlist = next?.first?.playlistId ?: return WorkManager.getInstance(context).cancelUniqueWork(WORK).let { }
        val now = ZonedDateTime.now()
        enqueue(context, WORK, playlist, Duration.between(now, PrefetchPolicy.at(next.second, now)))
    }

    /** The playlist of the hand-started download, for the screens that follow it. */
    @Volatile
    var fetching: String? = null
        private set

    /** Uses its own slot, so it never replaces the evening download of the next alarm. */
    fun now(context: Context, playlist: String) {
        fetching = playlist
        enqueue(context, WORK_NOW, playlist, Duration.ZERO)
    }

    /** Once an alarm is stopped, the titles just heard are replaced without waiting for the evening. */
    fun afterRing(context: Context, playlist: String?) {
        playlist?.let { enqueue(context, WORK_AFTER, it, Duration.ZERO) }
    }

    /** Downloads missing album covers quietly after audio preparation has finished. */
    fun covers(context: Context, playlist: String) {
        val request = OneTimeWorkRequestBuilder<CoverWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf(PrefetchWorker.KEY_PLAYLIST to playlist))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("$WORK_COVERS$playlist", ExistingWorkPolicy.REPLACE, request)
    }

    /** State of the hand-started download, null when there is none to show. */
    fun nowState(context: Context): Flow<WakeInfo.Download?> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(WORK_NOW).map { works ->
            works.firstOrNull()?.let(::toDownload).also { if (it == null) fetching = null }
        }

    private fun toDownload(info: WorkInfo): WakeInfo.Download? = when (info.state) {
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> WakeInfo.Download.Waiting
        WorkInfo.State.RUNNING -> running(info)
        WorkInfo.State.FAILED -> WakeInfo.Download.Failed
        else -> null
    }

    private fun running(info: WorkInfo) = WakeInfo.Download.Running(
        info.progress.getInt(PrefetchWorker.KEY_DONE, 0),
        info.progress.getInt(PrefetchWorker.KEY_TOTAL, 0),
    )

    private fun enqueue(context: Context, name: String, playlist: String, delay: Duration) {
        val request = OneTimeWorkRequestBuilder<PrefetchWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf(PrefetchWorker.KEY_PLAYLIST to playlist, PrefetchWorker.KEY_NOW to (name == WORK_NOW)))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }
}
