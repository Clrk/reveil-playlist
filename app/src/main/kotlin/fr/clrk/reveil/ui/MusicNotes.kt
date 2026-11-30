package fr.clrk.reveil.ui

import android.content.Context
import fr.clrk.reveil.core.Alarm
import fr.clrk.reveil.core.AlarmService
import fr.clrk.reveil.core.unused
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.Preparation
import fr.clrk.reveil.core.SpotifyReport
import fr.clrk.reveil.music.PrefetchScheduler
import fr.clrk.reveil.music.SpotifyChecks
import fr.clrk.reveil.core.WakeInfo
import fr.clrk.reveil.music.TrackCache

/** What the screens say about each alarm's music: ready offline, or being prepared right now from the [fetching] playlist. */
internal class MusicNotes(private val context: Context) {
    fun cached(playlist: String?): Int = playlist?.let { TrackCache(context, PlaylistId(it)).tracks().size } ?: 0

    private val leftBehind = mutableSetOf<String>()

    /** The playlist of a deleted alarm, when no other alarm uses it: its songs go once undo is no longer offered. */
    fun leftBehind(playlist: String?) { playlist?.let(leftBehind::add) }

    /** Removes the songs of the playlists left behind, unless an alarm uses them again by now. */
    fun freeUnused(alarms: AlarmService, scope: CoroutineScope) {
        val unused = alarms.unused(leftBehind)
        leftBehind.clear()
        scope.launch(Dispatchers.IO) { unused.forEach { TrackCache.clear(context, PlaylistId(it)) } }
    }

    /** Every playlist with songs on the phone is checked once: those no alarm uses go with the next clean-up. */
    fun checkStored() = TrackCache.playlists(context).forEach(::leftBehind)

    /** The preparation started by hand, while it runs. */
    fun preparing(download: WakeInfo.Download?, live: Map<String, SpotifyReport>): Preparing? {
        val playlist = PrefetchScheduler.fetching ?: return null
        return download?.let { Preparing(playlist, it, report(PlaylistId(playlist), live)) }
    }

    /** What the detail page of a playlist shows; null while there is nothing to show yet. */
    fun preparation(playlist: PlaylistId, live: Map<String, SpotifyReport>, running: Preparing?): Preparation? {
        val cache = TrackCache(context, playlist)
        val kept = Preparation.Kept(cache.tracks(), cache.played(), cache.known().size)
        val report = report(playlist, live)
        val download = running?.takeIf { it.playlist == playlist.value }?.download
        return Preparation(report, kept, download).takeIf { report != null || kept.tracks.isNotEmpty() }
    }

    private fun report(playlist: PlaylistId, live: Map<String, SpotifyReport>): SpotifyReport? =
        playlist.takeIf { it.isSpotify }?.let { SpotifyChecks.report(context, it, live) }

    /** Progress of the preparation running for this playlist, otherwise whether it is ready offline. */
    fun status(playlist: String, running: Preparing?): String =
        running?.takeIf { it.playlist == playlist }?.text ?: WakeInfo.offline(cached(playlist))

    fun offline(alarms: List<Alarm>, running: Preparing?): Map<String, String> = alarms.mapNotNull { alarm ->
        val text = running?.takeIf { it.playlist == alarm.playlistId }?.text
        (text ?: WakeInfo.offline(alarm, cached(alarm.playlistId)))?.let { alarm.id to it }
    }.toMap()

    /** How far the music of each alarm on the playlist being prepared is, while a download runs. */
    fun preparing(alarms: List<Alarm>, running: Preparing?): Map<String, Float> {
        val done = running?.fraction ?: return emptyMap()
        return alarms.filter { it.playlistId == running.playlist }.associate { it.id to done }
    }
}

/** The preparation started by hand: its playlist, its download and, for a Spotify playlist, the check of its titles. */
internal data class Preparing(val playlist: String, val download: WakeInfo.Download, val spotify: SpotifyReport?) {
    val text: String get() = WakeInfo.download(download, spotify)

    val fraction: Float?
        get() = when (download) {
            is WakeInfo.Download.Running -> running(download)
            WakeInfo.Download.Waiting -> 0f
            else -> null
        }

    private fun running(state: WakeInfo.Download.Running): Float =
        spotify?.let { WakeInfo.percent(state, it) / PERCENT } ?: (state.done.toFloat() / state.total.coerceAtLeast(1))

    private companion object {
        const val PERCENT = 100f
    }
}
