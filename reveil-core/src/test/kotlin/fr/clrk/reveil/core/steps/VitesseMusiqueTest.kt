package fr.clrk.reveil.core.steps

import fr.clrk.reveil.core.PitchGuard
import fr.clrk.reveil.core.bdd.FeatureRunner
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.TestFactory

class VitesseMusiqueWorld {
    val guard = PitchGuard()
    var nowMs = 10_000L
}

class VitesseMusiqueTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/vitesse-musique.feature", ::VitesseMusiqueWorld) {
        step("l'écran demande la vitesse \"(\\d+)\" %") { (percent) -> guard.ask(percent.toFloat() / 100, nowMs) }
        step("l'écran demande une vitesse qui n'est pas un nombre") { guard.ask(Float.NaN, nowMs) }
        step("l'écran ne dit plus rien pendant \"(\\d+)\" ms") { (ms) -> nowMs += ms.toLong() }
        step("la musique passe à \"(\\d+)\" %") { (percent) -> assertEquals(percent.toFloat() / 100, guard.next(nowMs)) }
        step("la vitesse de la musique ne change pas") { assertNull(guard.next(nowMs)) }
    }
}
