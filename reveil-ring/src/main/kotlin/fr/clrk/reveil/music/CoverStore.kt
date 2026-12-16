package fr.clrk.reveil.music

import fr.clrk.reveil.alarm.ringHost
import fr.clrk.reveil.core.SpotifyMatching
import fr.clrk.reveil.core.Track
import okhttp3.Request
import java.io.File

/**
 * Covers kept next to the tracks, so the ringing screen shows them without network.
 * Covers kept before the artist was checked (`.cover`) may show another song with the same title:
 * each is replaced once its new cover arrives, and still shown until then. Spotify ones were fetched by id: kept.
 */
class CoverStore internal constructor(private val dir: File, private val fetch: Fetch) {
    /** The cover kept for [track], null when it has none. */
    fun of(track: Track): File? = file(track.id).takeIf { it.exists() } ?: unchecked(track.id).takeIf { it.exists() }

    /** Fetches the covers still missing or unchecked; a failed one is tried again next time. */
    fun storeMissing(tracks: List<Track>) = tracks.filterNot { file(it.id).exists() }.forEach(::store)

    /** Best effort: a track without cover still rings. */
    internal fun store(track: Track) {
        if (track.id.startsWith(SpotifyMatching.PREFIX) && unchecked(track.id).renameTo(file(track.id))) return
        val url = fetch.host.coverOf(track) ?: return
        runCatching {
            val temp = File(dir, "${track.id}.$SUFFIX.part")
            temp.writeBytes(fetch.get(Request.Builder().url(url).build()))
            temp.renameTo(file(track.id))
            unchecked(track.id).delete()
        }
    }

    internal fun remove(id: String) {
        file(id).delete()
        unchecked(id).delete()
    }

    private fun file(id: String) = File(dir, "$id.$SUFFIX")

    private fun unchecked(id: String) = File(dir, "$id.$UNCHECKED")

    private companion object {
        const val SUFFIX = "art"
        const val UNCHECKED = "cover"
    }
}
