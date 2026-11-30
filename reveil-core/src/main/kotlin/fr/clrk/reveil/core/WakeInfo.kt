package fr.clrk.reveil.core

import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Texts that tell the user when an alarm will ring and whether its music is ready offline. */
object WakeInfo {
    data class NextCard(val title: String, val detail: String)

    /** A download the user started by hand. */
    sealed interface Download {
        data class Running(val done: Int, val total: Int) : Download
        data object Waiting : Download
        data object Failed : Download
    }

    private val day = DateTimeFormatter.ofPattern("EEE HH:mm", Locale.FRENCH)

    /** What to say right after saving or switching on an alarm; nothing when it will not ring. */
    fun announce(alarm: Alarm, now: ZonedDateTime): String? =
        NextTrigger.after(alarm, now)?.let { "Réveil dans ${Countdown.between(now, it)}" }

    fun next(next: Pair<Alarm, ZonedDateTime>?, now: ZonedDateTime): NextCard {
        val (_, at) = next ?: return NextCard("Aucun réveil prévu", "Touchez + pour en créer un")
        return NextCard(at.format(day), "dans ${Countdown.between(now, at)}")
    }

    fun skipped(alarm: Alarm, zone: ZoneId): String? = alarm.skipped?.let { "${it.atZone(zone).format(day)} sauté" }

    /** [spotify] is the check of a Spotify playlist's titles: it comes first and counts for half of the preparation. */
    fun download(state: Download, spotify: SpotifyReport? = null): String = when (state) {
        is Download.Running -> running(state, spotify)
        Download.Waiting -> "Préparation en attente d'une connexion"
        Download.Failed -> "Préparation impossible pour l'instant, nouvel essai la veille"
    }

    private fun running(state: Download.Running, spotify: SpotifyReport?): String =
        spotify?.let { "Préparation… ${percent(state, it)} %" } ?: running(state)

    private fun running(state: Download.Running) =
        if (state.total == 0) "Préparation…" else "Préparation… ${(state.done * PERCENT + state.total / 2) / state.total} %"

    /** How far a Spotify playlist is prepared: the search of its titles up to the half, then the download. */
    fun percent(state: Download.Running, spotify: SpotifyReport): Int = when {
        spotify.checking -> spotify.checked * HALF / spotify.total
        state.total == 0 -> HALF
        else -> HALF + state.done * HALF / state.total
    }

    fun offline(alarm: Alarm, cachedTracks: Int): String? = alarm.playlistId?.let { offline(cachedTracks) }

    /** The user only needs to know whether the alarm will play offline, not how many tracks are cached. */
    fun offline(cachedTracks: Int): String =
        if (cachedTracks > 0) "$READY Prête hors ligne" else "Sera prête la veille"

    /** Mark that opens a text saying the music is ready, so screens can highlight it. */
    const val READY = "✓"

    private const val PERCENT = 100
    private const val HALF = 50
}
