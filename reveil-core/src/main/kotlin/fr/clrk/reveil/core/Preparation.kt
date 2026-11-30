package fr.clrk.reveil.core

/**
 * How the music of an alarm is prepared, for its detail page: the titles on the phone for the alarm, then,
 * for a Spotify playlist ([spotify] is the check of its titles), the rest of the playlist.
 */
data class Preparation(val spotify: SpotifyReport?, val kept: Kept, val download: WakeInfo.Download? = null) {
    /** The titles on the phone, the ids of those already heard, and the size of the playlist when it is known (else 0). */
    data class Kept(val tracks: List<Track>, val played: Set<String> = emptySet(), val playlistSize: Int = 0)

    /** Where a title stands, in the order the page lists them; [note] is what its line says, if anything. */
    enum class Kind(val note: String? = null) {
        DOWNLOADED,
        PLAYED("déjà joué"),
        FOUND,
        PENDING("à rechercher"),
        MISSING("introuvable"),
    }

    data class Item(val title: CheckedTitle, val kind: Kind)

    /** A block of the page: its name with the number of its titles, a sentence about them, and the titles. */
    data class Block(val name: String, val summary: String?, val items: List<Item>)

    private val running get() = download as? WakeInfo.Download.Running

    private val onPhone = kept.tracks.map { it.id }.toSet()

    /** Every title of a Spotify playlist; for any other playlist, only the titles on the phone are known. */
    private val items: List<Item>
        get() {
            val titles = spotify?.titles ?: kept.tracks.map { CheckedTitle(it.title, TitleCheck.FOUND, it.id) }
            return titles.map { Item(it, kind(it)) }.sortedBy { it.kind }
        }

    /** Under the name of the playlist: how far the running preparation is, else what is on the phone and in the playlist. */
    val line: String get() = progress ?: listOfNotNull(stored, spotify?.let(::found) ?: size).joinToString(", ")

    private val progress: String?
        get() {
            val state = running ?: return null
            spotify?.takeIf { it.checking }?.let { return "Recherche sur YouTube Music : ${it.checked} titres sur ${it.total}" }
            return state.takeIf { it.total > 0 }?.let { "Téléchargement pour le réveil : ${it.done} sur ${it.total}" }
        }

    private val stored: String
        get() = if (onPhone.isEmpty()) "Téléchargement la veille du réveil" else "${count(onPhone.size, "titre")} sur le téléphone"

    private fun found(report: SpotifyReport) = "${count(report.found, "retrouvé")} sur ${report.total}"

    private val size: String? get() = kept.playlistSize.takeIf { it > 0 }?.let { "playlist de $it titres" }

    /** The titles the alarm will play, those already heard last; null when none is on the phone yet. */
    val phone: Block?
        get() = items.filter { it.kind <= Kind.PLAYED }.takeIf { it.isNotEmpty() }
            ?.let { Block("Sur le téléphone pour le réveil (${it.size})", null, it) }

    /** The other titles of a Spotify playlist: found on YouTube Music, still to search, then missing. */
    val rest: Block?
        get() = items.filter { it.kind > Kind.PLAYED }.takeIf { it.isNotEmpty() }
            ?.let { Block("Le reste de la playlist (${it.size})", summary(it), it) }

    private fun summary(rest: List<Item>): String {
        val counts = rest.groupingBy { it.kind }.eachCount()
        val parts = listOfNotNull(
            counts[Kind.FOUND]?.let { "${count(it, "titre")} ${plural(it, "retrouvé")} sur YouTube Music" },
            counts[Kind.MISSING]?.let { count(it, "introuvable") },
            counts[Kind.PENDING]?.let(::pending),
        )
        return parts.joinToString(", ") + "."
    }

    private fun pending(count: Int): String =
        if (running != null) "$count en cours de recherche" else "${count(count, "pas encore recherché")}"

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

    /** « 1 titre », « 2 titres ». */
    private fun count(count: Int, word: String) = "$count ${plural(count, word)}"

    private fun plural(count: Int, word: String) = if (count > 1) "${word}s" else word
}
