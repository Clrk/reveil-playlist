package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SpotifyLibrary
import fr.clrk.reveil.core.SpotifyPlayer
import fr.clrk.reveil.core.SpotifyPlaylists
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.core.spotifySource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.TestFactory
import java.io.IOException

/** Testing API: the Spotify web player answering as it does to its own pages, and the public page as a fallback. */
class SpotifyAccountWorld : SpotifyPlayer {
    var connected = true
    var working = true
    var expired = false
    var problem: String? = null
    private val library = mutableListOf<String>()
    private val liked = mutableListOf<String>()
    private var likedCount = 0
    private val privateTracks = mutableListOf<String>()
    private var publicPage: List<Pair<String, String>> = emptyList()
    var playlists: List<PlaylistChoice> = emptyList()
    var tracks: List<Track> = emptyList()

    private val mine = mutableListOf<String>()

    fun addPlaylist(name: String, owner: String) {
        library += SpotifyPlayerPages.playlist(name, owner)
    }

    /** My own playlists carry my Spotify identifier, not a name. */
    fun addMine(name: String) {
        mine += SpotifyPlayerPages.playlist(name, "22cq5w54c6vebqy3ve7ydkjzy")
        library += mine.last()
    }

    private fun library(variables: JsonObject): String {
        val own = variables.getValue("filters").jsonArray.any { it.jsonPrimitive.content == "By you" }
        val items = if (own) mine else listOf(SpotifyPlayerPages.liked(likedCount)) + library
        return SpotifyPlayerPages.library(items, variables.getValue("offset").jsonPrimitive.int)
    }

    fun addOthers() {
        library += SpotifyPlayerPages.playlist("Your Episodes", "Moi", "listen-later")
        library += """{"item":{"data":{"__typename":"Artist","uri":"spotify:artist:1"}}}"""
        library += """{"item":{"data":{"__typename":"Album","uri":"spotify:album:1"}}}"""
    }

    fun like(song: String, artist: String) {
        liked += SpotifyPlayerPages.track(song, artist)
        likedCount = liked.size
    }

    fun likeMany(count: Int) {
        likedCount = count
    }

    fun addPrivate(song: String, artist: String) {
        privateTracks += SpotifyPlayerPages.track(song, artist)
    }

    fun addPrivateRaw(item: String) {
        privateTracks += item
    }

    fun publish(song: String, artist: String) {
        publicPage = listOf(song to artist)
    }

    override fun likedPlaylist(): String = LIKED

    override fun ask(operation: String, variables: String): String =
        if (expired) EXPIRED else answer(operation, Json.parseToJsonElement(variables).jsonObject)

    private fun answer(operation: String, variables: JsonObject): String {
        if (!working) throw IOException("401")
        val offset = variables.getValue("offset").jsonPrimitive.int
        if (operation == "libraryV3") return library(variables)
        return SpotifyPlayerPages.contents(tracksOf(variables.getValue("uri").jsonPrimitive.content), offset)
    }

    private fun tracksOf(uri: String): List<String> = when (uri) {
        LIKED -> liked
        "spotify:playlist:$PRIVATE" -> privateTracks
        else -> throw IOException("404")
    }

    private val page = SpotifyPlaylists { SpotifyPages.playlist("Publique", "Quelqu'un", publicPage) }

    val account get() = SpotifyLibrary(this)

    val source get() = spotifySource(account.takeIf { connected }, page)

    companion object {
        const val LIKED = "spotify:playlist:37i9dQZF1F5p3rmiWPIYgZ"
        const val PRIVATE = "5G64fXgRPdbErkKNtn1Kkk"

        /** What the player answers, word for word, to a visitor who is not signed in. */
        const val EXPIRED = """{"data":{"me":null},"errors":[{"message":"Exception while fetching data (/me) : User is not authorized"}]}"""
    }
}

/** Builds the answers of the web player, 50 items a page, shaped like the real ones. */
object SpotifyPlayerPages {
    private const val PAGE = 50

    /** [album] is the raw `albumOfTrack` object, absent when null. */
    fun track(song: String, artist: String, album: String? = null): String {
        val id = song.filter { it.isLetterOrDigit() }
        val artists = """{"items":[{"profile":{"name":"$artist"},"uri":"spotify:artist:1"}]}"""
        val albumOfTrack = album?.let { ""","albumOfTrack":$it""" }.orEmpty()
        val data = """{"__typename":"Track","name":"$song","artists":$artists$albumOfTrack,"uri":"spotify:track:$id"}"""
        return """{"itemV2":{"__typename":"TrackResponseWrapper","data":$data}}"""
    }

    fun playlist(name: String, owner: String, format: String = ""): String {
        val id = name.filter { it.isLetterOrDigit() }.padEnd(22, 'x').take(22)
        val images = """{"items":[{"sources":[{"url":"https://i.scdn.co/$id"}]}]}"""
        val data = """"__typename":"Playlist","format":"$format","images":$images,"name":"$name","ownerV2":{"data":{"name":"$owner"}}"""
        return """{"item":{"data":{$data,"uri":"spotify:playlist:$id"}}}"""
    }

    fun liked(count: Int) =
        """{"item":{"data":{"__typename":"PseudoPlaylist","count":$count,"name":"Liked Songs","uri":"spotify:collection:tracks"}}}"""

    fun library(items: List<String>, offset: Int) =
        """{"data":{"me":{"libraryV3":{"items":[${page(items, offset)}],"totalCount":${items.size}}}}}"""

    fun contents(items: List<String>, offset: Int) =
        """{"data":{"playlistV2":{"content":{"items":[${page(items, offset)}],"totalCount":${items.size}}}}}"""

    private fun page(items: List<String>, offset: Int) = items.drop(offset).take(PAGE).joinToString(",")
}

private const val VALUE = "\"([^\"]*)\""

private fun StepRegistry<SpotifyAccountWorld>.librarySteps() {
    step("je suis connecté à Spotify") { connected = true }
    step("je ne suis pas connecté à Spotify") { connected = false }
    step("la connexion à Spotify ne marche plus") { working = false }
    val add: SpotifyAccountWorld.(List<String>) -> Unit = { (name, owner) -> addPlaylist(name, owner) }
    step("ma bibliothèque Spotify contient $VALUE de $VALUE avec \\d+ titres", add)
    step("elle contient $VALUE de $VALUE avec \\d+ titres", add)
    step("elle contient ma propre playlist $VALUE") { (name) -> addMine(name) }
    step("$VALUE est de $VALUE") { (name, author) -> assertEquals(author, playlists.single { it.title == name }.author) }
    step("elle contient aussi mes épisodes, un artiste et un album") { addOthers() }
    step("ma bibliothèque Spotify contient (\\d+) playlists") { (count) ->
        repeat(count.toInt()) { addPlaylist("Playlist $it", "Moi") }
    }
    step("j'ai liké (\\d+) titres") { (count) -> likeMany(count.toInt()) }
    step("j'ai liké $VALUE de $VALUE") { (song, artist) -> like(song, artist) }
    step("Spotify ne reconnaît plus ma session") { expired = true }
    step("j'ouvre mes playlists Spotify") { runCatching { playlists = account.playlists() }.onFailure { problem = it.message } }
    step("on me dit $VALUE") { (message) -> assertEquals(message, problem) }
    step("on me propose $VALUE") { (names) -> assertEquals(Formats.list(names), playlists.map { it.title }) }
    step("on me propose (\\d+) playlists") { (count) -> assertEquals(count.toInt(), playlists.size) }
    step("$VALUE compte (\\d+) titres") { (name, count) -> assertEquals(count.toLong(), playlists.single { it.title == name }.trackCount) }
}

private fun StepRegistry<SpotifyAccountWorld>.albumSteps() {
    val track = SpotifyPlayerPages::track
    step("ma playlist privée contient $VALUE de $VALUE sur l'album $VALUE") { (song, artist, album) ->
        addPrivateRaw(track(song, artist, """{"name":"$album","uri":"spotify:album:1"}"""))
    }
    step("ma playlist privée contient $VALUE de $VALUE sur un album sans nom") { (song, artist) ->
        addPrivateRaw(track(song, artist, """{"name":null}"""))
    }
    step("elle contient $VALUE de $VALUE sur un album au nom vide") { (song, artist) ->
        addPrivateRaw(track(song, artist, """{"uri":"spotify:album:2"}"""))
    }
    step("le titre $VALUE n'a pas d'album") { (title) -> assertEquals(null, tracks.single { it.title == title }.album) }
    step("le titre $VALUE est de l'album $VALUE") { (title, album) -> assertEquals(album, tracks.single { it.title == title }.album) }
}

private fun StepRegistry<SpotifyAccountWorld>.trackSteps() {
    step("ma playlist privée contient $VALUE de $VALUE et $VALUE de $VALUE") { (song, artist, song2, artist2) ->
        addPrivate(song, artist)
        addPrivate(song2, artist2)
    }
    step("ma playlist privée contient (\\d+) titres") { (count) -> repeat(count.toInt()) { addPrivate("Titre $it", "Artiste") } }
    step("ma playlist privée contient $VALUE de $VALUE, un épisode et un titre retiré") { (song, artist) ->
        addPrivate(song, artist)
        addPrivateRaw("""{"itemV2":{"__typename":"EpisodeResponseWrapper","data":{"__typename":"Episode","name":"Le journal"}}}""")
        addPrivateRaw("""{"itemV2":{"__typename":"NotFound","data":{"__typename":"NotFound"}}}""")
    }
    step("la page publique de la playlist contient $VALUE de $VALUE") { (song, artist) -> publish(song, artist) }
    step("le réveil lit ma playlist privée") { tracks = source.tracks(PlaylistId("sp_${SpotifyAccountWorld.PRIVATE}")) }
    step("le réveil lit mes titres likés") { tracks = source.tracks(PlaylistId(SpotifyLibrary.LIKED)) }
    step("le réveil lit la playlist publique") { tracks = source.tracks(PlaylistId("sp_${SpotifyAccountWorld.PRIVATE}")) }
    step("les titres lus sont (.+)") { (titles) ->
        assertEquals(Regex(VALUE).findAll(titles).map { it.groupValues[1] }.toList(), tracks.map { it.title })
    }
    step("(\\d+) titres sont lus") { (count) -> assertEquals(count.toInt(), tracks.size) }
}

class SpotifyCompteTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/spotify-compte.feature", ::SpotifyAccountWorld) {
        librarySteps()
        trackSteps()
        albumSteps()
    }
}
