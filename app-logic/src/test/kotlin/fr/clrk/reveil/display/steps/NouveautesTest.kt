package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.display.Changes
import fr.clrk.reveil.display.WhatsNew
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.TestFactory

/** Testing API: the notes file as written by hand, the version on the phone, and the last panel seen. */
class NouveautesWorld {
    private val written = linkedMapOf<String, MutableMap<String, MutableList<String>>>()
    var installed = ""
    var seen: String? = null

    fun write(version: String, section: String, phrase: String) {
        written.getOrPut(version) { linkedMapOf() }.getOrPut(section) { mutableListOf() } += phrase
    }

    private fun file() = written.entries.joinToString("\n\n") { (version, sections) ->
        "Version $version\n" + sections.entries.joinToString("\n") { (name, lines) -> "$name\n" + lines.joinToString("\n") }
    }

    fun panel(): Changes? = WhatsNew.toShow(WhatsNew.read(file()), installed, seen)
}

class NouveautesTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/nouveautes.feature", ::NouveautesWorld) {
        step("la version \"([^\"]+)\" apporte \"([^\"]+)\"") { (v, phrase) -> write(v, "Nouveau", phrase) }
        step("la version \"([^\"]+)\" corrige \"([^\"]+)\"") { (v, phrase) -> write(v, "Corrigé", phrase) }
        step("la version installée \"([^\"]+)\"") { (v) -> installed = v }
        step("le panneau déjà vu pour la version \"([^\"]+)\"") { (v) -> seen = v }
        step("une première installation") { seen = installed }
        step("un panneau jamais vu après une mise à jour") { seen = null }
        step("le panneau a pour titre \"([^\"]+)\"") { (title) -> assertEquals(title, panel()?.title) }
        step("il dit en nouveau \"([^\"]+)\"") { (lines) -> assertEquals(lines.split(" | "), panel()?.added) }
        step("il dit en corrigé \"([^\"]+)\"") { (lines) -> assertEquals(lines.split(" | "), panel()?.fixed) }
        step("il ne dit rien en corrigé") { assertEquals(emptyList<String>(), panel()?.fixed) }
        step("aucun panneau ne s'affiche") { assertNull(panel()) }
    }
}
