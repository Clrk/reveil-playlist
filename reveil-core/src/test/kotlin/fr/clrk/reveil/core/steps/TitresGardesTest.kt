package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.Track
import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.refreshedBy
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.TestFactory

class TitresGardesWorld {
    var kept = Track("id", "")
    var result = kept
}

class TitresGardesTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/titres-gardes.feature", ::TitresGardesWorld) {
        step("le téléphone garde $VALUE de l'album $VALUE") { (title, album) -> kept = Track("id", title, album) }
        step("le téléphone garde $VALUE sans album") { (title) -> kept = Track("id", title) }
        step("la playlist donne $VALUE de l'album $VALUE") { (title, album) -> result = kept.refreshedBy(Track("id", title, album)) }
        step("la playlist donne $VALUE sans album") { (title) -> result = kept.refreshedBy(Track("id", title)) }
        step("le morceau gardé s'appelle $VALUE de l'album $VALUE") { (title, album) -> assertEquals(Track("id", title, album), result) }
        step("le morceau gardé s'appelle $VALUE sans album") { (title) -> assertEquals(Track("id", title), result) }
    }

    private companion object {
        const val VALUE = "\"([^\"]*)\""
    }
}
