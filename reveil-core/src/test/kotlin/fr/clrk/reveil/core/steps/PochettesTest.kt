package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.TrackCover
import fr.clrk.reveil.core.WebPage
import fr.clrk.reveil.core.bdd.FeatureRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory
import java.io.IOException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class PochettesWorld {
    val requests = mutableListOf<String>()
    var spotifyOembed: String? = null
    var spotifyFails = false
    var deezerJson = """{"data":[]}"""
    var itunesJson = """{"results":[]}"""
    var offline = false
    var cover: String? = null

    val resolver: TrackCover
        get() = TrackCover(WebPage(::serve)) { track -> "https://fallback/${track.id}.jpg" }

    private fun serve(url: String): String {
        requests += url
        if (offline) throw IOException("offline")
        return route(url)
    }

    private fun route(url: String): String = when {
        url.startsWith("https://open.spotify.com/oembed") -> serveSpotify()
        url.startsWith("https://api.deezer.com/search") -> deezerJson
        url.startsWith("https://itunes.apple.com/search") -> itunesJson
        else -> ""
    }

    private fun serveSpotify(): String {
        if (spotifyFails) throw IOException("oembed down")
        val art = spotifyOembed ?: return "{}"
        return """{"thumbnail_url":"$art"}"""
    }
}

class PochettesTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/pochettes.feature", ::PochettesWorld) {
        step("Spotify oEmbed renvoie $VALUE pour le titre $VALUE") { (url, _) -> spotifyOembed = url }
        step("Spotify oEmbed échoue") { spotifyFails = true }
        step("Deezer renvoie $VALUE de $VALUE avec la pochette $VALUE") { (title, artist, art) ->
            deezerJson = """{"data":[{"title":"$title","artist":{"name":"$artist"},"album":{"cover_big":"$art"}}]}"""
        }
        step("Deezer ne répond rien") { deezerJson = """{"data":[]}""" }
        step("iTunes renvoie $VALUE de $VALUE avec la pochette $VALUE") { (title, artist, art) ->
            itunesJson = """{"results":[{"trackName":"$title","artistName":"$artist","artworkUrl100":"$art"}]}"""
        }
        step("iTunes ne répond rien") { itunesJson = """{"results":[]}""" }
        step("le réseau est coupé") { offline = true }
        step("on cherche la pochette du morceau $VALUE nommé $VALUE") { (id, title) ->
            cover = resolver.of(Track(id, title))
        }
        step("la pochette retenue est $VALUE") { (expected) -> assertEquals(expected, cover) }
        step("la pochette retenue est la miniature de secours $VALUE") { (expected) -> assertEquals(expected, cover) }
        step("la recherche Deezer portait sur $VALUE") { (expected) ->
            val url = requests.first { it.startsWith("https://api.deezer.com/search") }
            val query = URLDecoder.decode(url.substringAfter("q=").substringBefore("&"), StandardCharsets.UTF_8.name())
            assertEquals(expected, query)
        }
        step("aucune requête réseau n'a été envoyée") { assertTrue(requests.isEmpty()) }
    }

    private companion object {
        const val VALUE = "\"([^\"]*)\""
    }
}
