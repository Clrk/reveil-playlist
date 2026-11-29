package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.PlaylistChoice
import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.SpotifyLibrary
import fr.clrk.reveil.core.SpotifyPlaylists
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.core.spotifySource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.TestFactory
import java.io.IOException

/** Testing API: the signed-in Spotify Web API, as JSON pages, and the public page as a fallback. */
class SpotifyAccountWorld {
    var connected = true
    var working = true
    var oldShape = false
    private val library = mutableListOf<Triple<String, String, Int>>()
    private var liked = mutableListOf<Pair<String, String>>()
    private var likedCount = 0
    private var privateTracks = mutableListOf<String>()
    private var publicPage: List<Pair<String, String>> = emptyList()
    var playlists: List<PlaylistChoice> = emptyList()
    var tracks: List<Track> = emptyList()

    fun addPlaylist(name: String, owner: String, count: Int) {
        library += Triple(name, owner, count)
    }

    fun like(song: String, artist: String) {
        liked += song to artist
        likedCount = liked.size
    }

    fun likeMany(count: Int) {
        likedCount = count
    }

    fun addPrivate(song: String, artist: String) {
        privateTracks += SpotifyApiPages.track(song, artist, oldShape)
    }

    fun addPrivateRaw(item: String) {
        privateTracks += item
    }

    fun publish(song: String, artist: String) {
        publicPage = listOf(song to artist)
    }

    private fun api(url: String): String {
        if (!working) throw IOException("401")
        val route = routes().firstOrNull { url.startsWith(it.first) } ?: throw IOException("404 $url")
        return route.second(url)
    }

    private fun routes(): List<Pair<String, (String) -> String>> {
        val private: (String) -> String = { SpotifyApiPages.tracks(privateTracks, it) }
        return listOfNotNull(
            ME_PLAYLISTS to { url -> SpotifyApiPages.playlists(library, url, oldShape) },
            LIKED to { url -> SpotifyApiPages.tracks(liked.map { SpotifyApiPages.track(it.first, it.second, oldShape) }, url, likedCount) },
            ("$PLAYLISTS$PRIVATE/items" to private).takeUnless { oldShape },
            "$PLAYLISTS$PRIVATE/tracks" to private,
        )
    }

    private val page = SpotifyPlaylists { SpotifyPages.playlist("Publique", "Quelqu'un", publicPage) }

    val account get() = SpotifyLibrary(::api)

    val source get() = spotifySource(account.takeIf { connected }, page)

    companion object {
        const val ME_PLAYLISTS = "https://api.spotify.com/v1/me/playlists"
        const val LIKED = "https://api.spotify.com/v1/me/tracks"
        const val PLAYLISTS = "https://api.spotify.com/v1/playlists/"
        const val PRIVATE = "5G64fXgRPdbErkKNtn1Kkk"
    }
}

/** Builds Web API pages of 50 items, the « next » address pointing at the following offset. */
object SpotifyApiPages {
    private const val PAGE = 50

    fun track(song: String, artist: String, oldShape: Boolean): String {
        val key = if (oldShape) "track" else "item"
        val id = song.filter { it.isLetterOrDigit() }
        return """{"$key":{"type":"track","id":"$id","name":"$song","artists":[{"name":"$artist"}]}}"""
    }

    fun playlists(library: List<Triple<String, String, Int>>, url: String, oldShape: Boolean): String {
        val key = if (oldShape) "tracks" else "items"
        val items = library.map { (name, owner, count) ->
            val id = name.filter { it.isLetterOrDigit() }.padEnd(22, 'x').take(22)
            val cover = """"images":[{"url":"https://i.scdn.co/$id"}]"""
            """{"id":"$id","name":"$name","owner":{"display_name":"$owner"},"$key":{"total":$count},$cover}"""
        }
        return page(items, url, library.size)
    }

    fun tracks(items: List<String>, url: String, total: Int = items.size) = page(items, url, total)

    private fun page(items: List<String>, url: String, total: Int): String {
        val offset = Regex("offset=(\\d+)").find(url)?.groupValues?.get(1)?.toInt() ?: 0
        val next = if (offset + PAGE < items.size) "\"${url.substringBefore("?")}?offset=${offset + PAGE}&limit=$PAGE\"" else "null"
        return """{"items":[${items.drop(offset).take(PAGE).joinToString(",")}],"total":$total,"next":$next}"""
    }
}

private const val VALUE = "\"([^\"]*)\""

private fun StepRegistry<SpotifyAccountWorld>.librarySteps() {
    step("je suis connecté à Spotify") { connected = true }
    step("je ne suis pas connecté à Spotify") { connected = false }
    step("la connexion à Spotify ne marche plus") { working = false }
    step("Spotify répond à l'ancienne façon") { oldShape = true }
    val add: SpotifyAccountWorld.(List<String>) -> Unit = { (name, owner, count) -> addPlaylist(name, owner, count.toInt()) }
    step("ma bibliothèque Spotify contient $VALUE de $VALUE avec (\\d+) titres", add)
    step("elle contient $VALUE de $VALUE avec (\\d+) titres", add)
    step("ma bibliothèque Spotify contient (\\d+) playlists") { (count) ->
        repeat(count.toInt()) { addPlaylist("Playlist $it", "Moi", 1) }
    }
    step("j'ai liké (\\d+) titres") { (count) -> likeMany(count.toInt()) }
    step("j'ai liké $VALUE de $VALUE") { (song, artist) -> like(song, artist) }
    step("j'ouvre mes playlists Spotify") { playlists = account.playlists() }
    step("on me propose $VALUE") { (names) -> assertEquals(Formats.list(names), playlists.map { it.title }) }
    step("on me propose (\\d+) playlists") { (count) -> assertEquals(count.toInt(), playlists.size) }
    step("$VALUE compte (\\d+) titres") { (name, count) -> assertEquals(count.toLong(), playlists.single { it.title == name }.trackCount) }
}

private fun StepRegistry<SpotifyAccountWorld>.trackSteps() {
    step("ma playlist privée contient $VALUE de $VALUE et $VALUE de $VALUE") { (song, artist, song2, artist2) ->
        addPrivate(song, artist)
        addPrivate(song2, artist2)
    }
    step("ma playlist privée contient (\\d+) titres") { (count) -> repeat(count.toInt()) { addPrivate("Titre $it", "Artiste") } }
    step("ma playlist privée contient $VALUE de $VALUE, un épisode et un titre retiré") { (song, artist) ->
        addPrivate(song, artist)
        addPrivateRaw("""{"item":{"type":"episode","id":"ep1","name":"Le journal","artists":[]}}""")
        addPrivateRaw("""{"item":null}""")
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
    }
}
