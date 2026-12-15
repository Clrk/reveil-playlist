package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.display.SleeveText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.TestFactory

class TextePochetteWorld {
    var result: SleeveText? = null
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
        step("le titre imprimé est \"([^\"]+)\"") { (expected) -> assertEquals(expected, result?.title) }
        step("le sous-titre imprimé est \"([^\"]+)\"") { (expected) -> assertEquals(expected, result?.subtitle) }
        step("il n'y a pas d'autre texte que le sous-titre \"([^\"]+)\"") { (expected) ->
            assertEquals(expected, result?.subtitle)
        }
        step("il n'y a pas de sous-titre") { assertNull(result?.subtitle) }
        step("aucun texte n'est imprimé") { assertNull(result) }
    }
}
