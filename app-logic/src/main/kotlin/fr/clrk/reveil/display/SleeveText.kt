package fr.clrk.reveil.display

import java.text.Normalizer

/**
 * The lines printed under the cover on the vinyl sleeve: the track [title] and an optional [subtitle]
 * (artist, then the album, or the playlist name when the album is unknown). Returns null when nothing is known.
 */
data class SleeveText(val title: String, val subtitle: String?) {
    /**
     * The title cut between words into at most [max] lines that [fits]; the last line keeps the rest,
     * for the screen to end with « … ». A word longer than a line still starts it.
     */
    fun titleLines(fits: (String) -> Boolean, max: Int = 2): List<String> {
        val lines = mutableListOf<String>()
        var rest = title.split(' ').filter { it.isNotEmpty() }
        while (rest.isNotEmpty() && lines.size < max - 1) {
            val taken = (1..rest.size).lastOrNull { fits(rest.take(it).joinToString(" ")) } ?: 1
            lines += rest.take(taken).joinToString(" ")
            rest = rest.drop(taken)
        }
        if (rest.isNotEmpty()) lines += rest.joinToString(" ")
        return lines
    }

    companion object {
        private const val SEPARATOR = " · "

        /** Mentions that are not the song's name: featured artists (already in the artist line), versions, video. */
        private val MENTIONS = Regex(
            """\s*[(\[][^)\]]*(?:feat|ft\.|official|officiel|clip|vid[eé]o|audio|lyrics?|paroles|remaster|hd|4k|visuali[sz]er)""" +
                """[^)\]]*[)\]]|\s+-\s+[^-]*(?:remaster|radio edit|version|mono|stereo|st[eé]r[eé]o)[^-]*$""",
            RegexOption.IGNORE_CASE,
        )
        private val ASIDE = Regex("""\s*[(\[][^)\]]*[)\]]""")
        private val ACCENTS = Regex("""\p{InCombiningDiacriticalMarks}+""")

        fun of(trackTitle: String?, album: String?, playlistTitle: String?): SleeveText? {
            val cleanTrack = trackTitle.clean()
            if (cleanTrack == null) return playlistTitle.clean()?.let { SleeveText(it, null) }
            val parts = cleanTrack.split("·", limit = 2).map { it.trim() }
            val title = parts[0].ifBlank { cleanTrack }
            val artist = parts.getOrNull(1)?.ifBlank { null }
            val song = MENTIONS.replace(title, "").trim().ifEmpty { title }
            val record = record(album.clean(), playlistTitle.clean(), artist, song)
            val subtitle = listOfNotNull(artist, record).joinToString(SEPARATOR).ifBlank { null }
            return SleeveText(song, subtitle)
        }

        /** The album, unless it repeats the artist or the song; the playlist when the album is unknown. */
        private fun record(album: String?, playlist: String?, artist: String?, song: String): String? = when (album) {
            null -> playlist
            else -> album.takeUnless { sameName(it, artist) || sameName(it, song) }
        }

        /** A self-titled album (« Aliocha Schneider (Deluxe) ») or a single (« Ensemble ») says nothing more. */
        private fun sameName(album: String, artist: String?) = artist != null && key(album) == key(artist)

        private fun key(name: String) =
            ACCENTS.replace(Normalizer.normalize(ASIDE.replace(name, "").trim().lowercase(), Normalizer.Form.NFD), "")

        private fun String?.clean() = this?.trim()?.ifBlank { null }
    }
}
