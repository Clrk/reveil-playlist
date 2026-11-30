package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.PlaylistId
import fr.clrk.reveil.core.PlaylistLink
import fr.clrk.reveil.core.SearchResult
import fr.clrk.reveil.core.SpotifyMatching
import fr.clrk.reveil.core.SpotifyMemory
import fr.clrk.reveil.core.SpotifyPlaylists
import fr.clrk.reveil.core.SpotifyReport
import fr.clrk.reveil.core.SpotifyTitles
import fr.clrk.reveil.core.TextStore
import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.WithSpotify
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory
import java.io.IOException

/** Testing API: Spotify's public playlist page, YouTube Music, and what the alarm did with them. */
class SpotifyWorld {
    val link = "https://open.spotify.com/playlist/$SPOTIFY_ID?si=partage"
    private var title = ""
    private var owner = ""
    private val entries = mutableListOf<Pair<String, String>>()
    var published = true
    var reshaped = false
    var online = true
    val pagesRead = mutableListOf<String>()
    val youtubePlaylists = mutableMapOf<String, List<Track>>()
    val youtubeSongs = mutableMapOf<String, String>()
    val searches = mutableListOf<String>()
    var result: SearchResult = SearchResult.Idle
    var tracks: List<Track> = emptyList()
    var downloaded: String? = null
    var prepared: Track? = null
    var cover: String? = null
    var failure: Throwable? = null
    var youtubeUp = true
    val reports = mutableListOf<SpotifyReport>()
    var report: SpotifyReport? = null
    private var saved: String? = null
    private val disk = object : TextStore {
        override fun read() = saved

        override fun write(text: String) { saved = text }
    }

    fun publish(playlist: String, by: String) {
        title = playlist
        owner = by
    }

    fun add(song: String, artist: String) {
        entries += song to artist
    }

    fun addEpisode() {
        entries += SpotifyPages.EPISODE to "Podcast"
    }

    private fun page(url: String): String {
        pagesRead += url
        if (!online) throw IOException("hors-ligne")
        return when {
            !published -> SpotifyPages.NOT_FOUND
            reshaped -> SpotifyPages.RESHAPED
            else -> SpotifyPages.playlist(title, owner, entries)
        }
    }

    val spotify = SpotifyPlaylists(::page)

    private fun search(query: String): List<Track> {
        if (!youtubeUp) throw IOException("YouTube Music ne répond pas")
        searches += query
        return listOfNotNull(youtubeSongs[query]?.let { Track(it, query) })
    }

    /** What lives in the app's memory, lost on restart; the [disk] stays. */
    var titles = SpotifyTitles(SpotifyMemory(disk), ::search)
        private set

    fun restart() {
        titles = SpotifyTitles(SpotifyMemory(disk), ::search)
    }

    val reader get() = WithSpotify(spotify, titles, { id -> youtubePlaylists[id.value].orEmpty() }) { _, report -> reports += report }

    val matching get() = SpotifyMatching(titles) { track -> downloaded = track.id; "https://audio/${track.id}" }

    val playlist get() = PlaylistLink.parse(link)!!

    fun prepare(track: Track) {
        prepared = track
        runCatching { matching.streamUrl(track) }
        cover = matching.youtube(track)?.id
    }

    fun spotifyTrack(song: String, artist: String) = Track("sp_" + SpotifyPages.id(song), "$song · $artist")

    companion object {
        const val SPOTIFY_ID = "37i9dQZF1DXcBWIGoYBM5M"
    }
}

/** Builds pages shaped like Spotify's public playlist page (the embed player). */
object SpotifyPages {
    const val NOT_FOUND = "<html><body>Page not found</body></html>"
    const val RESHAPED = """<script id="__NEXT_DATA__" type="application/json">{"props":{"pageProps":{}}}</script>"""
    const val EPISODE = "Le journal du matin"

    fun id(song: String) = song.filter { it.isLetterOrDigit() }

    fun playlist(title: String, owner: String, entries: List<Pair<String, String>>): String {
        val tracks = entries.map { (song, artist) ->
            val kind = if (song == EPISODE) "episode" else "track"
            """{"entityType":"$kind","title":"$song","subtitle":"$artist","uri":"spotify:$kind:${id(song)}","duration":1000}"""
        }
        val entity = """{"type":"playlist","name":"$title","subtitle":"$owner",""" +
            """"coverArt":{"sources":[{"url":"https://i.scdn.co/image/cover"}]},"trackList":[${tracks.joinToString(",")}]}"""
        val data = """{"props":{"pageProps":{"state":{"data":{"entity":$entity}}}}}"""
        return """<html><head></head><body><script id="__NEXT_DATA__" type="application/json">$data</script></body></html>"""
    }
}

private const val VALUE = "\"([^\"]*)\""

internal fun <W> StepRegistry<W>.linkSteps() {
    step("le lien $VALUE désigne la playlist $VALUE") { (link, id) -> assertEquals(id, PlaylistLink.parse(link)?.value) }
    step("le lien $VALUE n'est pas une playlist") { (link) -> assertNull(PlaylistLink.parse(link)) }
    step("l'adresse de la playlist $VALUE est $VALUE") { (id, url) -> assertEquals(url, PlaylistLink.parse(id)?.url) }
}

private fun StepRegistry<SpotifyWorld>.pickSteps() {
    step("la playlist Spotify $VALUE de $VALUE contient $VALUE de $VALUE") { (playlist, by, song, artist) ->
        publish(playlist, by)
        add(song, artist)
    }
    step("elle contient $VALUE de $VALUE") { (song, artist) -> add(song, artist) }
    step("la playlist Spotify n'est pas publique") { published = false }
    step("la page Spotify a changé de forme") { reshaped = true }
    step("elle contient un épisode de podcast") { addEpisode() }
    step("le téléphone est hors-ligne") { online = false }
    step("je colle le lien de la playlist Spotify") { result = spotify.choice(PlaylistLink.parse(link)!!) }
    step("on me propose la playlist Spotify $VALUE de $VALUE avec (\\d+) titres") { (title, by, count) ->
        val choice = (result as SearchResult.Found).playlists.single()
        assertEquals(listOf("sp_${SpotifyWorld.SPOTIFY_ID}", title, by, count.toLong(), "https://i.scdn.co/image/cover"),
            listOf(choice.id.value, choice.title, choice.author, choice.trackCount, choice.thumbnail))
    }
    step("on m'indique « (.+) »") { (message) -> assertEquals(SearchResult.Message(message), result) }
}

private fun StepRegistry<SpotifyWorld>.readSteps() {
    step("le réveil (?:lit|a lu) la playlist Spotify") {
        failure = runCatching { tracks = reader.tracks(playlist) }.exceptionOrNull()
        report = reports.lastOrNull()
    }
    step("la lecture échoue, pour réessayer plus tard") { assertTrue(failure is NoSuchElementException) }
    step("les titres à jouer sont (.+)") { (titles) ->
        assertEquals(Regex(VALUE).findAll(titles).map { it.groupValues[1] }.toList(), tracks.map { it.title })
        assertTrue(tracks.all { it.id.startsWith("sp_") })
    }
    step("la playlist YouTube $VALUE contient le morceau $VALUE") { (id, track) -> youtubePlaylists[id] = listOf(Track(track, "Matin")) }
    step("le réveil lit la playlist YouTube $VALUE") { (id) -> tracks = reader.tracks(PlaylistId(id)) }
    step("le morceau à jouer est $VALUE") { (id) -> assertEquals(listOf(id), tracks.map { it.id }) }
    step("Spotify n'a pas été consulté") { assertEquals(emptyList<String>(), pagesRead) }
}

private fun StepRegistry<SpotifyWorld>.matchSteps() {
    step("YouTube Music trouve le morceau $VALUE pour $VALUE") { (id, query) -> youtubeSongs[query] = id }
    step("le réveil prépare le titre Spotify $VALUE de $VALUE") { (song, artist) -> prepare(spotifyTrack(song, artist)) }
    step("le réveil prépare le morceau YouTube $VALUE") { (id) -> prepare(Track(id, "Matin")) }
    step("il télécharge le morceau YouTube $VALUE") { (id) -> assertEquals(id, downloaded) }
    step("la pochette est celle du morceau YouTube $VALUE") { (id) -> assertEquals(id, cover) }
    step("le titre n'est pas téléchargé") { assertNull(downloaded) }
    step("aucune recherche n'a été faite sur YouTube Music") { assertEquals(emptyList<String>(), searches) }
}

private fun StepRegistry<SpotifyWorld>.checkSteps() {
    step("le téléphone redémarre") { restart() }
    step("la playlist contient maintenant $VALUE de $VALUE") { (song, artist) -> add(song, artist) }
    step("YouTube Music ne répond pas") { youtubeUp = false }
    step("j'ouvre la liste des titres de la playlist Spotify") { restart(); report = titles.report(playlist) }
    step("la vérification indique « (.+) »(, en cours)?") { (summary, checking) -> assertReport(report!!, summary, checking) }
    step("$VALUE est marqué introuvable") { (title) -> assertEquals(listOf(title), report!!.missing) }
    step("chaque titre n'a été cherché qu'une fois sur YouTube Music") { assertEquals(searches.distinct(), searches) }
    step("la dernière recherche sur YouTube Music est $VALUE") { (query) -> assertEquals(query, searches.last()) }
    step("la vérification a d'abord indiqué « (.+) »(, en cours)?") { (summary, checking) -> assertReport(reports[0], summary, checking) }
    step("elle a ensuite indiqué « (.+) »(, en cours)?") { (summary, checking) -> assertReport(reports[1], summary, checking) }
    step("elle s'est terminée sur « (.+) »") { (summary) -> assertReport(reports.last(), summary, "") }
    step("la liste des titres est vide") { assertEquals(0, report!!.total) }
}

private fun assertReport(report: SpotifyReport, summary: String, checking: String) =
    assertEquals(summary to checking.isNotEmpty(), report.summary to report.checking)

class SpotifyTest {
    private fun StepRegistry<SpotifyWorld>.all() {
        linkSteps()
        pickSteps()
        readSteps()
        matchSteps()
        checkSteps()
    }

    @TestFactory
    fun scenarios() = FeatureRunner.run("features/spotify.feature", ::SpotifyWorld) { all() }

    @TestFactory
    fun verification() = FeatureRunner.run("features/spotify-verification.feature", ::SpotifyWorld) { all() }
}
