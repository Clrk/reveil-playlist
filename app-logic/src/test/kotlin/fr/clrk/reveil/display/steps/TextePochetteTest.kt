package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.display.SleeveText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.TestFactory

class TextePochetteWorld {
    var result: SleeveText? = null
    var lines = listOf<String>()
}

class TextePochetteTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/texte-pochette.feature", ::TextePochetteWorld) {
        step("on prépare le texte pour le morceau \"([^\"]*)\" de l'album \"([^\"]*)\" et la playlist \"([^\"]*)\"") {
            (track, album, playlist) -> result = SleeveText.of(track, album, playlist)
        }
        step("on prépare le texte pour le morceau \"([^\"]*)\" et la playlist \"([^\"]*)\"") { (track, playlist) ->
            result = SleeveText.of(track, null, playlist)
        }
        step("on prépare le texte pour le morceau \"([^\"]*)\" sans playlist") { (track) ->
            result = SleeveText.of(track, null, null)
        }
        step("on prépare le texte sans morceau et la playlist \"([^\"]*)\"") { (playlist) ->
            result = SleeveText.of(null, null, playlist)
        }
        lineSteps()
        step("le titre imprimé est \"([^\"]+)\"") { (expected) -> assertEquals(expected, result?.title) }
        step("le sous-titre imprimé est \"([^\"]+)\"") { (expected) -> assertEquals(expected, result?.subtitle) }
        step("il n'y a pas d'autre texte que le sous-titre \"([^\"]+)\"") { (expected) ->
            assertEquals(expected, result?.subtitle)
        }
        step("il n'y a pas de sous-titre") { assertNull(result?.subtitle) }
        step("aucun texte n'est imprimé") { assertNull(result) }
    }
}

private fun StepRegistry<TextePochetteWorld>.lineSteps() {
    step("le titre \"([^\"]*)\" est imprimé sur des lignes de (\\d+) caractères") { (title, width) ->
        lines = SleeveText(title, null).titleLines({ it.length <= width.toInt() })
    }
    step("il occupe les lignes \"([^\"]*)\" et \"([^\"]*)\"") { (first, second) -> assertEquals(listOf(first, second), lines) }
    step("il occupe la seule ligne \"([^\"]*)\"") { (only) -> assertEquals(listOf(only), lines) }
}
