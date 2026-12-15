package fr.clrk.reveil.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.Normalizer

/**
 * Resolves a true square album cover URL for a [Track]:
 * 1. Spotify tracks (`sp_<id>`) query Spotify's public oEmbed endpoint (no key, official square art).
 * 2. Other tracks (or oEmbed failure) search Deezer (500x500) then iTunes (600x600) with a cleaned title,
 *    verifying the result shares significant words with the query so unrelated art is never shown.
 *    Only titles naming their artist are searched: a bare title ("Ensemble") exists by many artists.
 * 3. Falls back to [fallback] (YouTube thumbnail) when nothing matches or the network is unavailable.
 */
class TrackCover(
    private val web: WebPage,
    private val fallback: (Track) -> String? = { null },
) {
    fun of(track: Track): String? =
        spotifyCover(track) ?: searchCover(cleanQuery(track.title)) ?: fallback(track)

    private fun spotifyCover(track: Track): String? {
        if (!track.id.startsWith(SpotifyMatching.PREFIX)) return null
        val spotifyId = track.id.removePrefix(SpotifyMatching.PREFIX)
        return readJson("$SPOTIFY_OEMBED$spotifyId") { it.text("thumbnail_url") }
    }

    private fun searchCover(query: String?): String? {
        if (query == null || parts(query).size < 2) return null
        val encoded = URLEncoder.encode(query.replace('·', ' ').replace(SPACES, " "), StandardCharsets.UTF_8.name())
        return deezerCover(query, encoded) ?: itunesCover(query, encoded)
    }

    private fun deezerCover(query: String, encoded: String): String? = readJson("$DEEZER_SEARCH$encoded&limit=1") { root ->
        val item = root.getValue("data").jsonArray.first().jsonObject
        val candidate = "${item.text("title")} ${item.getValue("artist").jsonObject.text("name")}"
        item.getValue("album").jsonObject.text("cover_big").takeIf { matches(query, candidate) }
    }

    private fun itunesCover(query: String, encoded: String): String? = readJson("$ITUNES_SEARCH$encoded&entity=song&limit=1") { root ->
        val item = root.getValue("results").jsonArray.first().jsonObject
        val candidate = "${item.text("trackName")} ${item.text("artistName")}"
        item.text("artworkUrl100").replace(ITUNES_SMALL, ITUNES_LARGE).takeIf { matches(query, candidate) }
    }

    private fun readJson(url: String, extract: (JsonObject) -> String?): String? = runCatching {
        extract(Json.parseToJsonElement(web.get(url)).jsonObject)?.ifBlank { null }
    }.getOrNull()

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    companion object {
        private const val SPOTIFY_OEMBED = "https://open.spotify.com/oembed?url=https://open.spotify.com/track/"
        private const val DEEZER_SEARCH = "https://api.deezer.com/search?q="
        private const val ITUNES_SEARCH = "https://itunes.apple.com/search?term="
        private const val ITUNES_SMALL = "100x100bb"
        private const val ITUNES_LARGE = "600x600bb"
        private const val UNKNOWN_TITLE = "Titre inconnu"
        private const val MIN_WORD_LENGTH = 3

        private val NOISE = Regex(
            """[\(\[][^\)\]]*(?:official|officiel|clip|vid[eé]o|audio|lyrics?|paroles?|hd|4k|hq|visualizer|mv|m/v)[^\)\]]*[\)\]]""",
            RegexOption.IGNORE_CASE,
        )
        private val SPACES = Regex("""\s+""")
        private val SEPARATOR = Regex("""\s+[·–—-]\s+""")
        private val WORD = Regex("""[a-z0-9]+""")
        private val ACCENTS = Regex("""\p{InCombiningDiacriticalMarks}+""")

        internal fun cleanQuery(raw: String): String? {
            val cleaned = NOISE.replace(raw, " ").replace(SPACES, " ").trim()
            return cleaned.takeIf { it.isNotEmpty() && !it.equals(UNKNOWN_TITLE, ignoreCase = true) }
        }

        /** Title and artist must each be found: the same title by another artist is not this track. */
        internal fun matches(query: String, candidate: String): Boolean {
            val candidateWords = words(candidate).toSet()
            val parts = parts(query).map(::words).filter { it.isNotEmpty() }
            return parts.size >= 2 && parts.all { part -> part.count { it in candidateWords } * 2 >= part.size }
        }

        /** « Titre · Artiste » (Spotify) or « Artiste - Titre » (YouTube). */
        private fun parts(query: String): List<String> = query.split(SEPARATOR)

        private fun words(text: String): List<String> {
            val normalized = ACCENTS.replace(Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD), "")
            return WORD.findAll(normalized).map { it.value }.filter { it.length >= MIN_WORD_LENGTH }.toList()
        }
    }
}
