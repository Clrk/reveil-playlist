package fr.clrk.reveil.core

/**
 * How the preparation of a Spotify playlist goes, for its detail page: which titles YouTube Music has,
 * and which of them are on the phone for the alarm ([downloaded] holds their ids).
 */
data class SpotifyPreparation(val report: SpotifyReport, val downloaded: Set<String>, val download: WakeInfo.Download? = null) {
    enum class Kind { DOWNLOADED, FOUND, MISSING, PENDING }

    data class Section(val kind: Kind, val name: String, val titles: List<CheckedTitle>)

    private val running get() = download as? WakeInfo.Download.Running

    private val groups: Map<Kind, List<CheckedTitle>> get() = report.titles.groupBy(::kind)

    /** « 58 titres retrouvés sur 62 sur YouTube Music », or how far the search is while it runs. */
    val search: String
        get() = if (running != null && report.checking) {
            "Recherche sur YouTube Music : ${report.checked} titres sur ${report.total}"
        } else {
            "${report.summary} sur YouTube Music"
        }

    /** How many titles are on the phone for the alarm, or how far their download is. */
    val cache: String
        get() {
            val kept = groups[Kind.DOWNLOADED].orEmpty().size
            running?.takeIf { it.total > 0 }?.let { return "Téléchargement pour le réveil : ${it.done} sur ${it.total}" }
            if (kept == 0) return "Téléchargement la veille du réveil"
            return "$kept ${if (kept > 1) "téléchargés" else "téléchargé"} pour le prochain réveil"
        }

    /** The titles by where they stand, the ones the alarm will play first; empty sections are left out. */
    val sections: List<Section>
        get() = Kind.entries.mapNotNull { kind -> groups[kind]?.let { Section(kind, name(kind, it.size), it) } }

    private fun kind(title: CheckedTitle): Kind = when {
        title.check == TitleCheck.PENDING -> Kind.PENDING
        title.check == TitleCheck.MISSING -> Kind.MISSING
        title.id in downloaded -> Kind.DOWNLOADED
        else -> Kind.FOUND
    }

    private fun name(kind: Kind, count: Int): String = when (kind) {
        Kind.DOWNLOADED -> "Téléchargés pour le réveil ($count)"
        Kind.FOUND -> "Retrouvés sur YouTube Music ($count${others(count)})"
        Kind.MISSING -> "Introuvables, ignorés ($count)"
        Kind.PENDING -> "$pending ($count)"
    }

    private val pending get() = if (running != null) "Recherche en cours" else "Pas encore recherchés"

    /** « 43 autres » once some titles are listed above as downloaded. */
    private fun others(count: Int): String = when {
        Kind.DOWNLOADED !in groups -> ""
        count > 1 -> " autres"
        else -> " autre"
    }
}
