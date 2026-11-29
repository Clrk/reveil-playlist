package fr.clrk.reveil.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap

/** Port to the web: the text of a public page. */
fun interface WebPage {
    fun get(url: String): String
}

/** A Spotify playlist as its public page shows it: Spotify plays nothing for us, we only read its titles. */
data class SpotifyPlaylist(val title: String, val owner: String, val cover: String?, val tracks: List<Track>)

/**
 * Spotify playlists, read from their public page (the embed player, no account, first 100 titles).
 * Each title becomes a track with a `sp_` id and a « Titre · Artiste » title, checked on YouTube Music by [SpotifyTitles].
 */
class SpotifyPlaylists(private val web: WebPage) : PlaylistSource {
    fun read(id: PlaylistId): SpotifyPlaylist? = SpotifyPage.parse(web.get(id.url))

    override fun tracks(id: PlaylistId): List<Track> = read(id)?.tracks ?: throw NoSuchElementException("Playlist Spotify illisible")

    /** What the picker shows for a pasted link. */
    fun choice(id: PlaylistId): SearchResult {
        val playlist = runCatching { read(id) }.getOrElse { return SearchResult.Message(OFFLINE) }
            ?: return SearchResult.Message(NOT_FOUND)
        val author = if (playlist.owner == SPOTIFY) SPOTIFY else "${playlist.owner} sur $SPOTIFY"
        val choice = PlaylistChoice(id, playlist.title, author, playlist.tracks.size.toLong(), playlist.cover)
        return SearchResult.Found(listOf(choice))
    }

    private companion object {
        const val SPOTIFY = "Spotify"
        const val OFFLINE = "Spotify ne répond pas. Vérifiez votre connexion et réessayez."
        const val NOT_FOUND = "Cette playlist Spotify est introuvable. Vérifiez qu'elle est publique."
    }
}

/** Reads the JSON the embed page carries in its `__NEXT_DATA__` script; null when the page has none we understand. */
internal object SpotifyPage {
    private val data = Regex("""<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    private const val TRACK = "spotify:track:"

    fun parse(html: String): SpotifyPlaylist? = runCatching {
        val json = Json.parseToJsonElement(checkNotNull(data.find(html)).groupValues[1])
        playlist(json.at("props", "pageProps", "state", "data", "entity"))
    }.getOrNull()

    private fun playlist(entity: JsonObject): SpotifyPlaylist {
        val items = entity.getValue("trackList").jsonArray.map { it.jsonObject }
        val tracks = items.filter { it.text("uri").startsWith(TRACK) }.map(::track)
        val cover = entity.at("coverArt").getValue("sources").jsonArray.firstOrNull()?.jsonObject?.text("url")
        return SpotifyPlaylist(entity.text("name"), entity.text("subtitle"), cover, tracks)
    }

    private fun track(item: JsonObject) =
        Track(SpotifyMatching.PREFIX + item.text("uri").removePrefix(TRACK), "${item.text("title")} · ${item.text("subtitle")}")

    private fun JsonElement.at(vararg keys: String): JsonObject = keys.fold(jsonObject) { current, key -> current.getValue(key).jsonObject }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content
}

/** Spotify playlists are read from Spotify; every other playlist from [others]. */
class WithSpotify(
    private val spotify: PlaylistSource,
    private val titles: SpotifyTitles,
    private val others: PlaylistSource,
    private val progress: (PlaylistId, SpotifyReport) -> Unit = { _, _ -> },
) : PlaylistSource {
    override fun tracks(id: PlaylistId): List<Track> = if (id.isSpotify) spotifyTracks(id) else others.tracks(id)

    /** Reads the playlist, then checks its new titles on YouTube Music; titles missing there are left out. */
    private fun spotifyTracks(id: PlaylistId): List<Track> {
        return titles.check(id, spotify.tracks(id)) { progress(id, it) }
    }
}

/** Plays a Spotify title through the YouTube Music song found for it. */
class SpotifyMatching(private val titles: SpotifyTitles, private val streams: StreamResolver) : StreamResolver {
    override fun streamUrl(track: Track): String =
        streams.streamUrl(youtube(track) ?: throw NoSuchElementException("Introuvable sur YouTube Music : ${track.title}"))

    /** The YouTube track behind [track] (itself for a YouTube track), or null when YouTube Music has no match. */
    fun youtube(track: Track): Track? = if (track.id.startsWith(PREFIX)) titles.youtube(track) else track

    companion object {
        const val PREFIX = "sp_"
    }
}
