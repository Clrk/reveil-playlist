package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.display.NoteRules
import fr.clrk.reveil.display.WhatsNew
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory

/** Testing API: a notes file, written line by line, and what the writing rules say about it. */
class RedactionWorld {
    var file = ""

    fun phrase(text: String) { file = "Version 1.0\nNouveau\n$text" }

    fun problems() = NoteRules.problems(file)
}

class RedactionNouveautesTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/redaction-nouveautes.feature", ::RedactionWorld) {
        step("la phrase \"([^\"]+)\"") { (text) -> phrase(text) }
        step("la version \"([^\"]+)\" qui apporte (\\d+) phrases") { (v, n) ->
            file = "Version $v\nNouveau\n" + (1..n.toInt()).joinToString("\n") { "Le réveil sonne $it fois." }
        }
        step("le fichier \"([^\"]+)\"") { (lines) -> file = lines.split(" / ").joinToString("\n") }
        step("elle est acceptée") { assertEquals(emptyList<String>(), problems()) }
        step("elle est refusée : \"([^\"]+)\"") { (why) -> assertEquals(listOf("Ligne 3 : $why"), problems()) }
        step("le fichier est refusé : \"([^\"]+)\"") { (why) -> assertTrue(why in problems(), "$why absent de ${problems()}") }
        step("le fichier des nouveautés de l'app est accepté") {
            assertEquals(emptyList<String>(), NoteRules.problems(WhatsNew.bundledText()))
        }
        step("la version de l'app a ses nouveautés") {
            val version = requireNotNull(System.getProperty("app.version")) { "app.version manque au test" }
            assertTrue(WhatsNew.bundled().any { it.version == version }, "Écrivez les nouveautés de la version $version")
        }
    }
}
