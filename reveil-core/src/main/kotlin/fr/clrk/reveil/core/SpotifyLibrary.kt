package fr.clrk.reveil.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.io.IOException

/** The Spotify web player with the session the user opened in the app: it answers the questions its own pages ask. */
interface SpotifyPlayer {
    /** The JSON answer to one of the player's operations, asked with its variables as JSON. */
    fun ask(operation: String, variables: String): String

    /** The address of the playlist behind « Titres likés ». */
    fun likedPlaylist(): String
}

/** The signed-in Spotify library, read the way open.spotify.com reads it. */
class SpotifyLibrary(private val player: SpotifyPlayer) : PlaylistSource {
    /** « Titres likés » first when Spotify lists them, then every playlist of the library. */
    fun playlists(): List<PlaylistChoice> {
        val all = library(PLAYLISTS)
        val mine = runCatching { library(PLAYLISTS, OWN).map { it.text("uri") }.toSet() }.getOrDefault(emptySet())
        return all.mapNotNull { playlist(it, mine) }
    }

    private fun library(vararg filters: String) = pages(LIBRARY, "me", "libraryV3") { library(filters) }.map { it.at("item", "data") }

    override fun tracks(id: PlaylistId): List<Track> {
        val uri = if (id.value == LIKED) player.likedPlaylist() else PLAYLIST + id.value.removePrefix(PlaylistId.SPOTIFY)
        return pages(CONTENTS, "playlistV2", "content") { contents(uri) }.mapNotNull { track(it.at("itemV2", "data")) }
    }

    /** What the player sends with its own question about the library: playlists only, folders opened. */
    private fun JsonObjectBuilder.library(filters: Array<out String>) {
        putJsonArray("filters") { filters.forEach(::add) }
        putJsonArray("features") { FEATURES.forEach(::add) }
        putJsonArray("expandedFolders") { }
        put("order", JsonNull)
        put("folderUri", JsonNull)
        put("textFilter", "")
        put("flatten", true)
        put("includeFoldersWhenFlattening", false)
    }

    private fun JsonObjectBuilder.contents(uri: String) {
        put("uri", uri)
        put("includeEpisodeContentRatingsV2", false)
    }

    /** Every item of a list the player gives page by page. */
    private fun pages(operation: String, vararg path: String, more: JsonObjectBuilder.() -> Unit): List<JsonObject> {
        val items = mutableListOf<JsonObject>()
        repeat(MAX_PAGES) {
            val variables = buildJsonObject {
                put("offset", items.size)
                put("limit", PAGE)
                more()
            }
            val page = Json.parseToJsonElement(player.ask(operation, variables.toString())).jsonObject.signedIn().at("data", *path)
            val found = page.getValue("items").jsonArray.map { it.jsonObject }
            items += found
            if (found.isEmpty() || items.size >= page.text("totalCount").toInt()) return items
        }
        return items
    }

    /** A playlist of the library; null for « Vos épisodes » and for what is not a playlist. */
    private fun playlist(data: JsonObject, mine: Set<String>): PlaylistChoice? = when (data.text("__typename")) {
        "PseudoPlaylist" -> PlaylistChoice(PlaylistId(LIKED), "Titres likés", "Vous sur Spotify", data.text("count").toLong())
        "Playlist" -> data.takeIf { it.text("format") != EPISODES }?.let { choice(it, mine) }
        else -> null
    }

    private fun choice(data: JsonObject, mine: Set<String>): PlaylistChoice {
        val cover = runCatching { data.at("images").getValue("items").jsonArray.first().jsonObject.cover() }.getOrNull()
        val owner = data.at("ownerV2", "data").text("name")
        val author = if (owner == SPOTIFY) SPOTIFY else "${if (data.text("uri") in mine) "Vous" else owner} sur $SPOTIFY"
        val id = PlaylistId(PlaylistId.SPOTIFY + data.text("uri").removePrefix(PLAYLIST))
        return PlaylistChoice(id, data.text("name"), author, -1, cover)
    }

    private fun JsonObject.cover(): String = getValue("sources").jsonArray.first().jsonObject.text("url")

    /** A title of a playlist; null for an episode or a title no longer on Spotify. */
    private fun track(data: JsonObject): Track? {
        if (data.text("__typename") != "Track") return null
        val artists = data.at("artists").getValue("items").jsonArray.joinToString(", ") { it.jsonObject.at("profile").text("name") }
        val album = ((data["albumOfTrack"] as? JsonObject)?.get("name") as? JsonPrimitive)?.contentOrNull?.ifBlank { null }
        return Track(SpotifyMatching.PREFIX + data.text("uri").removePrefix(TRACK), "${data.text("name")} · $artists", album)
    }

    /** The player answers « me: null » to a session it no longer knows. */
    private fun JsonObject.signedIn(): JsonObject = also { if (at("data")["me"] is JsonNull) throw IOException(EXPIRED) }

    private fun JsonObject.at(vararg keys: String): JsonObject = keys.fold(this) { current, key -> current.getValue(key).jsonObject }

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    companion object {
        /** The « Titres likés » of the signed-in user, kept like a playlist. */
        const val LIKED = "sp_liked"

        /** The operations of the web player this library asks. */
        const val LIBRARY = "libraryV3"
        const val CONTENTS = "fetchPlaylistContents"
        private const val PLAYLIST = "spotify:playlist:"
        private const val TRACK = "spotify:track:"
        private const val EPISODES = "listen-later"
        private const val SPOTIFY = "Spotify"
        private const val PAGE = 50
        private const val PLAYLISTS = "Playlists"
        private const val OWN = "By you"
        private const val EXPIRED = "Spotify ne reconnaît plus votre session, reconnectez-vous"
        private val FEATURES = listOf("LIKED_SONGS", "YOUR_EPISODES_V2")
        private const val MAX_PAGES = 40
    }
}

/** Spotify titles: with the signed-in account first (private playlists, liked titles), else from the public page. */
fun spotifySource(account: SpotifyLibrary?, page: SpotifyPlaylists): PlaylistSource =
    account?.let { FallbackPlaylistSource(it, page) } ?: page
