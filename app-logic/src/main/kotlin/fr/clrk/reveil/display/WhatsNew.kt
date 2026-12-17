package fr.clrk.reveil.display

/** What a new version changes for the person: the new things, then the fixes, as written in the notes file. */
data class Changes(val version: String, val added: List<String>, val fixed: List<String>) {
    /** The small line above « Ce qui change ». */
    val title get() = "Version $version"
}

/**
 * The « Ce qui change » panel shown once after an update. Its words come from `nouveautes.txt`, written by hand
 * for each version (see [NoteRules]):
 * ```
 * Version 0.9.24
 * Nouveau
 * Le panneau dit ce qui change.
 * Corrigé
 * La pochette montre le bon artiste.
 * ```
 */
object WhatsNew {
    const val NEW = "Nouveau"
    const val FIXED = "Corrigé"

    /** Absolute, so it still resolves once R8 has moved this class. */
    private const val FILE = "/fr/clrk/reveil/display/nouveautes.txt"

    /** Every version of the notes [text], as written. */
    fun read(text: String): List<Changes> = NotesFile.parse(text).versions

    /** The notes file shipped in the app. */
    fun bundledText(): String = requireNotNull(WhatsNew::class.java.getResource(FILE)) { "Introuvable : $FILE" }.readText()

    fun bundled(): List<Changes> = read(bundledText())

    /**
     * What the panel shows on the [installed] version: every version since the one [seen] last, newest first, under
     * the installed version's title; null when nothing new was written. With no panel [seen] yet (the first update
     * since panels exist), only the installed version: a fresh install marks its own version as seen.
     */
    fun toShow(notes: List<Changes>, installed: String, seen: String?): Changes? {
        val shown = notes.filter { unseen(it.version, installed, seen) }.sortedWith { a, b -> Releases.compare(b.version, a.version) }
        return Changes(installed, shown.flatMap(Changes::added), shown.flatMap(Changes::fixed))
            .takeIf { it.added.isNotEmpty() || it.fixed.isNotEmpty() }
    }

    private fun unseen(version: String, installed: String, seen: String?): Boolean {
        val upTo = Releases.compare(version, installed)
        return if (seen == null) upTo == 0 else upTo <= 0 && Releases.compare(version, seen) > 0
    }
}

/** The notes file read line by line: its versions, every phrase with its line number, and what is misplaced. */
internal class NotesFile private constructor() {
    val versions = mutableListOf<Changes>()
    val phrases = mutableListOf<Pair<Int, String>>()
    val misplaced = mutableListOf<String>()
    private var section: MutableList<String>? = null
    private var current: Pair<MutableList<String>, MutableList<String>>? = null

    private fun line(number: Int, text: String) = when {
        text.isEmpty() -> Unit
        text.startsWith(VERSION) -> version(text.removePrefix(VERSION).trim())
        text in SECTIONS -> section(number, text)
        else -> phrase(number, text)
    }

    private fun version(name: String) {
        val added = mutableListOf<String>()
        val fixed = mutableListOf<String>()
        versions += Changes(name, added, fixed)
        current = added to fixed
        section = null
    }

    private fun section(number: Int, name: String) {
        val (added, fixed) = current ?: return misplace("Ligne $number : mettez « Version x.y.z » avant la rubrique")
        section = if (name == WhatsNew.NEW) added else fixed
    }

    private fun phrase(number: Int, text: String) {
        val into = section ?: return misplace("Ligne $number : mettez la phrase sous « ${WhatsNew.NEW} » ou « ${WhatsNew.FIXED} »")
        into += text
        phrases += number to text
    }

    private fun misplace(problem: String) { misplaced += problem }

    companion object {
        private const val VERSION = "Version "
        private val SECTIONS = setOf(WhatsNew.NEW, WhatsNew.FIXED)

        fun parse(text: String) = NotesFile().apply { text.lines().forEachIndexed { i, raw -> line(i + 1, raw.trim()) } }
    }
}
