package fr.clrk.reveil.display

/**
 * The two lines printed under the cover on the vinyl sleeve: the track [title] and an optional [subtitle]
 * (artist and/or album/playlist name). Returns null when neither is known.
 */
data class SleeveText(val title: String, val subtitle: String?) {
    companion object {
        private const val SEPARATOR = " · "

        fun of(trackTitle: String?, playlistTitle: String?): SleeveText? {
            val cleanTrack = trackTitle?.trim()?.ifBlank { null }
            val cleanPlaylist = playlistTitle?.trim()?.ifBlank { null }
            if (cleanTrack == null) return cleanPlaylist?.let { SleeveText(it, null) }
            val parts = cleanTrack.split("·", limit = 2).map { it.trim() }
            val title = parts[0].ifBlank { cleanTrack }
            val artist = parts.getOrNull(1)?.ifBlank { null }
            val subtitle = listOfNotNull(artist, cleanPlaylist).joinToString(SEPARATOR).ifBlank { null }
            return SleeveText(title, subtitle)
        }
    }
}
