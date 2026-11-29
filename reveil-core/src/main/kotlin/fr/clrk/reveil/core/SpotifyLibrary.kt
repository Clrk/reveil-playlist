package fr.clrk.reveil.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The signed-in Spotify library, through the Web API with the session the user opened in the app.
 * [api] answers an address with its JSON, already authorised.
 */
class SpotifyLibrary(private val api: WebPage) : PlaylistSource {
    /** « Titres likés » first, then every playlist of the library. */
    fun playlists(): List<PlaylistChoice> {
        val liked = PlaylistChoice(PlaylistId(LIKED), "Titres likés", "Vous sur Spotify", likedCount())
        return listOf(liked) + pages("$API/me/playlists?limit=$PAGE").map(::playlist)
    }

    override fun tracks(id: PlaylistId): List<Track> {
        val entries = if (id.value == LIKED) pages("$API/me/tracks?limit=$PAGE") else playlistEntries(id)
        return entries.mapNotNull(::track)
    }

    /** A playlist's titles at their current address, or at the older one when Spotify does not know it. */
    private fun playlistEntries(id: PlaylistId): List<JsonObject> {
        val playlist = "$API/playlists/${id.value.removePrefix(PlaylistId.SPOTIFY)}"
        return runCatching { pages("$playlist/items?limit=$PAGE") }.getOrElse { pages("$playlist/tracks?limit=$PAGE") }
    }

    private fun likedCount(): Long = json(api.get("$API/me/tracks?limit=1")).number("total")

    /** Every item, following « next » from page to page. */
    private fun pages(first: String): List<JsonObject> {
        val items = mutableListOf<JsonObject>()
        var url: String? = first
        repeat(MAX_PAGES) {
            val page = json(api.get(url ?: return items))
            items += page.getValue("items").jsonArray.map { it.jsonObject }
            url = page.getValue("next").jsonPrimitive.contentOrNull
        }
        return items
    }

    private fun json(text: String) = Json.parseToJsonElement(text).jsonObject

    private fun playlist(item: JsonObject): PlaylistChoice {
        val count = (item["items"] ?: item.getValue("tracks")).jsonObject.number("total")
        val cover = runCatching { item.getValue("images").jsonArray.first().jsonObject.text("url") }.getOrNull()
        val owner = item.getValue("owner").jsonObject.text("display_name")
        val author = if (owner == SPOTIFY) SPOTIFY else "$owner sur $SPOTIFY"
        return PlaylistChoice(PlaylistId(PlaylistId.SPOTIFY + item.text("id")), item.text("name"), author, count, cover)
    }

    /** A title of a playlist; null for an episode or a title no longer on Spotify. */
    private fun track(entry: JsonObject): Track? {
        val item = (entry["item"] ?: entry["track"]) as? JsonObject ?: return null
        if (item.text("type") != "track") return null
        val artists = item.getValue("artists").jsonArray.joinToString(", ") { it.jsonObject.text("name") }
        return Track(SpotifyMatching.PREFIX + item.text("id"), "${item.text("name")} · $artists")
    }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.number(key: String): Long = text(key).toLong()

    companion object {
        /** The « Titres likés » of the signed-in user, kept like a playlist. */
        const val LIKED = "sp_liked"
        private const val API = "https://api.spotify.com/v1"
        private const val SPOTIFY = "Spotify"
        private const val PAGE = 50
        private const val MAX_PAGES = 20
    }
}

/** Spotify titles: with the signed-in account first (private playlists, liked titles), else from the public page. */
fun spotifySource(account: SpotifyLibrary?, page: SpotifyPlaylists): PlaylistSource =
    account?.let { FallbackPlaylistSource(it, page) } ?: page
