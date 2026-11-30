package fr.clrk.reveil.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** What the phone keeps about Spotify: each playlist's titles and, for each title, its YouTube id ("" when there is none). */
class SpotifyMemory(private val store: TextStore) {
    @Serializable
    private data class Saved(val playlists: Map<String, Map<String, String>> = emptyMap(), val matches: Map<String, String> = emptyMap())

    private var saved: Saved = load()

    @Synchronized
    fun titles(playlist: PlaylistId): List<Track> = saved.playlists[playlist.value].orEmpty().map { (id, title) -> Track(id, title) }

    @Synchronized
    fun rememberTitles(playlist: PlaylistId, tracks: List<Track>) =
        save(saved.copy(playlists = saved.playlists + (playlist.value to tracks.associate { it.id to it.title })))

    @Synchronized
    fun match(track: Track): String? = saved.matches[track.id]

    @Synchronized
    fun rememberMatch(track: Track, youtubeId: String) = save(saved.copy(matches = saved.matches + (track.id to youtubeId)))

    private fun save(next: Saved) {
        saved = next
        store.write(json.encodeToString(Saved.serializer(), next))
    }

    private fun load(): Saved = try {
        store.read()?.let { json.decodeFromString(Saved.serializer(), it) } ?: Saved()
    } catch (_: SerializationException) {
        Saved()
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** Where a Spotify title stands on YouTube Music. */
enum class TitleCheck { FOUND, MISSING, PENDING }

data class CheckedTitle(val title: String, val check: TitleCheck, val id: String = "")

/** How the check of a playlist's titles is going: « 41 titres retrouvés sur 62 ». */
data class SpotifyReport(val titles: List<CheckedTitle>) {
    val total: Int get() = titles.size
    val found: Int get() = titles.count { it.check == TitleCheck.FOUND }
    val checked: Int get() = titles.count { it.check != TitleCheck.PENDING }
    val checking: Boolean get() = titles.any { it.check == TitleCheck.PENDING }
    val missing: List<String> get() = titles.filter { it.check == TitleCheck.MISSING }.map { it.title }
    val summary: String get() = if (found > 1) "$found titres retrouvés sur $total" else "$found titre retrouvé sur $total"
}

/** Checks each Spotify title once on YouTube Music (« titre artiste », first song found) and remembers the answer. */
class SpotifyTitles(private val memory: SpotifyMemory, private val search: TrackSearch) {
    /** The last check of [playlist], as kept on the phone: readable offline. */
    fun report(playlist: PlaylistId): SpotifyReport = report(memory.titles(playlist))

    /**
     * Remembers [tracks] as the titles of [playlist], checks those never checked, telling [progress] after each one.
     * Stops at the first failed search, leaving the rest to check next time. Returns the titles not known to be missing.
     */
    fun check(playlist: PlaylistId, tracks: List<Track>, progress: (SpotifyReport) -> Unit = {}): List<Track> {
        memory.rememberTitles(playlist, tracks)
        progress(report(tracks))
        tracks.filter { memory.match(it) == null }.all { track ->
            runCatching { find(track) }.onSuccess { progress(report(tracks)) }.isSuccess
        }
        return tracks.filter { memory.match(it) != MISSING }
    }

    /** The YouTube song for a Spotify title, searched only if it was never checked; null when YouTube Music has none. */
    fun youtube(track: Track): Track? {
        val id = memory.match(track) ?: find(track)
        return id.takeIf { it != MISSING }?.let { Track(it, track.title) }
    }

    private fun find(track: Track): String {
        val id = search.search(track.title.replace(" · ", " ")).firstOrNull()?.id ?: MISSING
        memory.rememberMatch(track, id)
        return id
    }

    private fun report(tracks: List<Track>) = SpotifyReport(tracks.map { CheckedTitle(it.title, state(it), it.id) })

    private fun state(track: Track): TitleCheck = when (memory.match(track)) {
        null -> TitleCheck.PENDING
        MISSING -> TitleCheck.MISSING
        else -> TitleCheck.FOUND
    }

    private companion object {
        const val MISSING = ""
    }
}
