package fr.clrk.reveil.display

/**
 * How the notes file must be written, in « facile à lire et à comprendre » (FALC): short phrases, a capital and a
 * full stop, « vous », no technical word. A test reads the real file with these rules: a badly written phrase stops
 * the version from going out. A rule cannot tell whether a phrase is clear: the review still reads it.
 */
object NoteRules {
    const val LONGEST = 60
    const val MOST = 5

    /** Each problem of the notes [text], in plain words: none means it can ship. */
    fun problems(text: String): List<String> {
        val file = NotesFile.parse(text)
        return file.misplaced + file.phrases.flatMap { (n, phrase) -> phrase(phrase).map { "Ligne $n : $it" } } +
            file.versions.flatMap(::version) + twice(file.versions)
    }

    private fun phrase(text: String): List<String> = CHECKS.mapNotNull { it(text) } + jargon(text)

    private fun version(changes: Changes): List<String> = listOfNotNull(
        "${changes.title} : aucune phrase".takeIf { changes.added.isEmpty() && changes.fixed.isEmpty() },
        "${changes.title} : $MOST phrases au plus par rubrique".takeIf { maxOf(changes.added.size, changes.fixed.size) > MOST },
    )

    private fun twice(versions: List<Changes>) =
        versions.groupBy(Changes::version).filterValues { it.size > 1 }.keys.map { "Version $it : écrite deux fois" }

    private fun jargon(text: String) = JARGON.filter { (word, _) -> word(word).containsMatchIn(text) }
        .map { (word, instead) -> if (instead == null) "ne nommez pas YouTube" else "mot technique « $word » : dites « $instead »" }

    private fun word(word: String) = Regex("(?<![\\p{L}])$word(?![\\p{L}])", RegexOption.IGNORE_CASE)

    private val TUTOIEMENT = Regex("(?<![\\p{L}])(tu|te|toi|ton|ta|tes|t')(?![\\p{L}])", RegexOption.IGNORE_CASE)

    private val CHECKS: List<(String) -> String?> = listOf(
        { t -> "trop longue (${t.length} caractères, $LONGEST au plus)".takeIf { t.length > LONGEST } },
        { t -> "commencez par une majuscule".takeIf { !t.first().isUpperCase() } },
        { t -> "finissez par un point".takeIf { !t.endsWith(".") } },
        { t -> "pas de tiret long".takeIf { '—' in t || '–' in t } },
        { t -> "vouvoyez : « tu » devient « vous »".takeIf { TUTOIEMENT.containsMatchIn(t) } },
    )

    /** Words the person does not need, and how to say it instead; null: a name kept out of public texts. */
    private val JARGON = listOf(
        "api" to "ce que vous voyez changer",
        "apk" to "la nouvelle version",
        "bug" to "ce qui marchait mal",
        "cache" to "gardé sur le téléphone",
        "crash" to "l'app se fermait",
        "newpipe" to "la musique",
        "oembed" to "les pochettes",
        "refactor" to "ce que vous voyez changer",
        "sdk" to "ce que vous voyez changer",
        "timeout" to "ne répondait pas",
        "url" to "le lien",
        "youtube" to null,
    )
}
