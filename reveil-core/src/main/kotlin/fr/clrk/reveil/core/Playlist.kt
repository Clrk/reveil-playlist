package fr.clrk.reveil.core

import java.net.URI
import java.net.URISyntaxException

/** A YouTube (Music) playlist identifier, e.g. PL..., OLAK5uy_..., RDCLAK..., or sp_... for a Spotify playlist. */
@JvmInline
value class PlaylistId(val value: String) {
    val isSpotify: Boolean get() = value.startsWith(SPOTIFY)

    /** The page an extractor reads: YouTube's playlist page, or Spotify's public embed player. */
    val url: String get() = if (isSpotify) {
        "https://open.spotify.com/embed/playlist/${value.removePrefix(SPOTIFY)}"
    } else {
        "https://www.youtube.com/playlist?list=$value"
    }

    companion object {
        const val SPOTIFY = "sp_"
    }
}

/** [album] is known when the source gives it (YouTube Music, Spotify with the account), for the sleeve at ring time. */
data class Track(val id: String, val title: String, val album: String? = null)

/** The kept track renamed as [fresh] reads it, unless [fresh] knows less: a read without account has no artist nor album. */
fun Track.refreshedBy(fresh: Track): Track {
    val title = if (ARTIST in title && ARTIST !in fresh.title) title else fresh.title
    return Track(id, title, fresh.album ?: album)
}

private const val ARTIST = " · "

/** Port to an extractor (NewPipeExtractor, yt-dlp...) listing the tracks of a playlist. */
fun interface PlaylistSource {
    fun tracks(id: PlaylistId): List<Track>
}

/** Turns whatever the user pasted (share link, browse link, bare id) into a [PlaylistId]. */
object PlaylistLink {
    private val idPattern = Regex("^((PL|OLAK5uy_|RD|UU|FL)[A-Za-z0-9_-]+|LM|sp_[A-Za-z0-9]{22})$")
    private val spotifyPattern =
        Regex("""^(?:https://open\.spotify\.com/(?:intl-[a-z-]+/)?playlist/|spotify:playlist:)([A-Za-z0-9]{22})(?:[?#].*)?$""")
    private val hosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")
    private const val BROWSE_PREFIX = "/browse/VL"

    fun parse(text: String): PlaylistId? {
        val input = text.trim()
        val candidate = if (idPattern.matches(input)) input else fromSpotify(input) ?: fromUrl(input)
        return candidate?.takeIf { idPattern.matches(it) }?.let(::PlaylistId)
    }

    private fun fromSpotify(input: String): String? =
        spotifyPattern.find(input)?.let { PlaylistId.SPOTIFY + it.groupValues[1] }

    private fun fromUrl(input: String): String? {
        val uri = try { URI(input) } catch (_: URISyntaxException) { return null }
        if (uri.host !in hosts) return null
        return listParameter(uri) ?: uri.path.takeIf { it.startsWith(BROWSE_PREFIX) }?.removePrefix(BROWSE_PREFIX)
    }

    private fun listParameter(uri: URI): String? = uri.rawQuery.orEmpty()
        .split("&")
        .map { it.substringBefore("=") to it.substringAfter("=", "") }
        .firstOrNull { it.first == "list" }
        ?.second
}

/** Port to an extractor turning a track into a playable audio stream URL. */
fun interface StreamResolver {
    fun streamUrl(track: Track): String
}
