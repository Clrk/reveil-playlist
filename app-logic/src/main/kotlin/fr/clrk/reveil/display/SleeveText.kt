package fr.clrk.reveil.display

/**
 * The two lines printed under the cover on the vinyl sleeve: the track [title] and an optional [subtitle]
 * (artist, then the album, or the playlist name when the album is unknown). Returns null when nothing is known.
 */
data class SleeveText(val title: String, val subtitle: String?) {
    companion object {
        private const val SEPARATOR = " · "

        fun of(trackTitle: String?, album: String?, playlistTitle: String?): SleeveText? {
            val cleanTrack = trackTitle.clean()
            val cleanPlaylist = album.clean() ?: playlistTitle.clean()
            if (cleanTrack == null) return cleanPlaylist?.let { SleeveText(it, null) }
            val parts = cleanTrack.split("·", limit = 2).map { it.trim() }
            val title = parts[0].ifBlank { cleanTrack }
            val artist = parts.getOrNull(1)?.ifBlank { null }
            val subtitle = listOfNotNull(artist, cleanPlaylist).joinToString(SEPARATOR).ifBlank { null }
            return SleeveText(title, subtitle)
        }

        private fun String?.clean() = this?.trim()?.ifBlank { null }
    }
}
