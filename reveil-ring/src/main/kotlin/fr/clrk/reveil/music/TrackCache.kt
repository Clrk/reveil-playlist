package fr.clrk.reveil.music

import android.content.Context
import androidx.core.content.edit
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.StoredTrack
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.refreshedBy
import fr.clrk.reveil.alarm.ringHost
import org.json.JSONObject
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.time.Instant

/** Audio files pre-downloaded for one playlist, plus the tracks already heard at wake-up. */
class TrackCache(private val context: Context, playlist: PlaylistId) {
    private val dir = folder(context, playlist).apply { mkdirs() }
    private val index = File(dir, "index.json")
    private val prefs = prefs(context, playlist)
    private val fetch = Fetch(context)

    /** The covers of the kept tracks, for the ringing screen offline. */
    val covers = CoverStore(dir, fetch)

    fun tracks(): List<Track> = titles().values.filter { file(it.id).exists() }

    fun file(track: Track) = file(track.id)

    fun store(track: Track, streamUrl: String) {
        val temp = File(dir, "${track.id}.part")
        fetch.ranged(streamUrl, temp)
        temp.renameTo(file(track.id))
        writeTitles(titles() + (track.id to track))
    }

    /** Kept tracks take the playlist's current titles and albums, e.g. with the artist now read: covers are searched with it. */
    fun retitle(tracks: List<Track>) {
        val fresh = tracks.associateBy { it.id }
        val kept = titles()
        val renamed = kept.mapValues { (id, track) -> fresh[id]?.let(track::refreshedBy) ?: track }
        if (renamed != kept) writeTitles(renamed)
    }

    fun remove(id: String) {
        file(id).delete()
        covers.remove(id)
        writeTitles(titles() - id)
    }

    fun played(): Set<String> = prefs.getStringSet(PLAYED, emptySet()).orEmpty()

    fun markPlayed(track: Track) = prefs.edit { putStringSet(PLAYED, played() + track.id) }

    fun forgetPlayed() = prefs.edit { remove(PLAYED) }

    /** Track ids of the playlist at the last download, to spot the ones added since. */
    fun known(): Set<String> = prefs.getStringSet(KNOWN, emptySet()).orEmpty()

    fun remember(tracks: List<Track>) = prefs.edit { putStringSet(KNOWN, tracks.map { it.id }.toSet()) }

    private fun file(id: String) = File(dir, "$id.audio")


    /** Each id gives the title, or { title, album } since albums are kept: older indexes still read. */
    private fun titles(): Map<String, Track> {
        if (!index.exists()) return emptyMap()
        val json = JSONObject(index.readText())
        return json.keys().asSequence().associateWith { id ->
            json.optJSONObject(id)?.let { Track(id, it.getString(TITLE), it.optString(ALBUM).ifEmpty { null }) }
                ?: Track(id, json.getString(id))
        }
    }

    private fun writeTitles(tracks: Map<String, Track>) {
        val json = JSONObject()
        tracks.forEach { (id, track) -> json.put(id, JSONObject().put(TITLE, track.title).putOpt(ALBUM, track.album)) }
        val temp = File(dir, "index.json.part")
        temp.writeText(json.toString())
        temp.renameTo(index)
    }

    companion object {
        private const val PLAYED = "played"
        private const val KNOWN = "known"
        private const val TITLE = "title"
        private const val ALBUM = "album"

        private fun folder(context: Context, playlist: PlaylistId) = File(context.filesDir, "tracks/${playlist.value}")

        private fun prefs(context: Context, playlist: PlaylistId) =
            context.getSharedPreferences("played-${playlist.value}", Context.MODE_PRIVATE)

        /** The playlists with songs on the phone. */
        fun playlists(context: Context): List<String> = File(context.filesDir, "tracks").list().orEmpty().toList()

        /** Removes every song of the playlist from the phone, once no alarm uses it any more. */
        fun clear(context: Context, playlist: PlaylistId) {
            folder(context, playlist).deleteRecursively()
            prefs(context, playlist).edit { clear() }
        }
    }
}

/** Size and arrival time of each kept track, for the host's library rules. */
fun TrackCache.stored(): List<StoredTrack> = tracks().map { track ->
    val file = file(track)
    StoredTrack(track.id, file.length(), Instant.ofEpochMilli(file.lastModified()))
}

/** Downloads through the host's client. */
internal class Fetch(private val context: Context) {
    val host get() = context.ringHost

    fun get(request: Request): ByteArray = host.downloads.newCall(request).execute().use { response ->
        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
        response.body.bytes()
    }

    /** YouTube throttles big responses: fetch the file in ranged chunks. */
    fun ranged(url: String, target: File) = target.outputStream().use { out ->
        var start = 0L
        do {
            val bytes = get(Request.Builder().url(url).header("Range", "bytes=$start-${start + CHUNK - 1}").build())
            out.write(bytes)
            start += bytes.size
        } while (bytes.size.toLong() == CHUNK)
    }

    private companion object {
        const val CHUNK = 1_000_000L
    }
}
