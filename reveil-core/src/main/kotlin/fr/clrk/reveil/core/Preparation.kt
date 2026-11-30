package fr.clrk.reveil.core

/**
 * How the music of an alarm is prepared, for its detail page: the titles on the phone, those already heard,
 * and for a Spotify playlist ([spotify] is the check of its titles) those YouTube Music has or not.
 */
data class Preparation(val spotify: SpotifyReport?, val kept: Kept, val download: WakeInfo.Download? = null) {
    /** The titles on the phone, the ids of those already heard, and the size of the playlist when it is known (else 0). */
    data class Kept(val tracks: List<Track>, val played: Set<String> = emptySet(), val playlistSize: Int = 0)

    enum class Kind(val label: String) {
        DOWNLOADED("Téléchargés pour le réveil"),
        PLAYED("Déjà joués, bientôt remplacés"),
        FOUND("Retrouvés sur YouTube Music"),
        MISSING("Introuvables, ignorés"),
        PENDING("Pas encore recherchés"),
    }

    data class Section(val kind: Kind, val name: String, val titles: List<CheckedTitle>)

    private val running get() = download as? WakeInfo.Download.Running

    private val onPhone = kept.tracks.map { it.id }.toSet()

    /** Every title of a Spotify playlist; for any other playlist, only the titles on the phone are known. */
    private val titles get() = spotify?.titles ?: kept.tracks.map { CheckedTitle(it.title, TitleCheck.FOUND, it.id) }

    private val groups: Map<Kind, List<CheckedTitle>> get() = titles.groupBy(::kind)

    /** The lines under the name of the playlist: what YouTube Music has, and what is on the phone. */
    val lines: List<String> get() = listOfNotNull(spotify?.let(::search), cache, size)

    /** « 58 titres retrouvés sur 62 sur YouTube Music », or how far the search is while it runs. */
    private fun search(report: SpotifyReport): String = if (running != null && report.checking) {
        "Recherche sur YouTube Music : ${report.checked} titres sur ${report.total}"
    } else {
        "${report.summary} sur YouTube Music"
    }

    /** How many titles are on the phone for the alarm, or how far their download is. */
    private val cache: String
        get() {
            val count = onPhone.size
            running?.takeIf { it.total > 0 }?.let { return "Téléchargement pour le réveil : ${it.done} sur ${it.total}" }
            if (count == 0) return "Téléchargement la veille du réveil"
            return "$count ${if (count > 1) "téléchargés" else "téléchargé"} pour le prochain réveil"
        }

    private val size: String?
        get() = kept.playlistSize.takeIf { spotify == null && it > 0 }?.let { "Playlist de $it titres sur YouTube Music" }

    /** The titles by where they stand, the ones the alarm will play first; empty sections are left out. */
    val sections: List<Section>
        get() = Kind.entries.mapNotNull { kind -> groups[kind]?.let { Section(kind, name(kind, it.size), it) } }

    private fun kind(title: CheckedTitle): Kind = when (title.check) {
        TitleCheck.PENDING -> Kind.PENDING
        TitleCheck.MISSING -> Kind.MISSING
        TitleCheck.FOUND -> found(title.id)
    }

    private fun found(id: String): Kind = when (id) {
        !in onPhone -> Kind.FOUND
        in kept.played -> Kind.PLAYED
        else -> Kind.DOWNLOADED
    }

    private fun name(kind: Kind, count: Int): String = "${label(kind)} ($count${if (kind == Kind.FOUND) others(count) else ""})"

    private fun label(kind: Kind): String = if (kind == Kind.PENDING && running != null) "Recherche en cours" else kind.label

    /** « 43 autres » once some titles are listed above as being on the phone. */
    private fun others(count: Int): String = when {
        onPhone.isEmpty() -> ""
        count > 1 -> " autres"
        else -> " autre"
    }
}
