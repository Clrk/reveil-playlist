package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.core.bdd.StepRegistry
import fr.clrk.reveil.display.Pitch
import fr.clrk.reveil.display.Platter
import fr.clrk.reveil.display.Turntable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory

private const val FRAME_MS = 10L
private const val NUMBER = "\"(-?\\d+)\""

class MainSurLeDisqueWorld {
    var pitch = Pitch()
    var platter = Platter(0f, 0f, 1f, 1f, 0f)

    /** Plays [ms] frame by frame, as the screen does. */
    fun frames(ms: Long, frame: (Pitch) -> Pitch) = repeat((ms / FRAME_MS).toInt()) { pitch = frame(pitch) }
}

class MainSurLeDisqueTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/main-sur-le-disque.feature", ::MainSurLeDisqueWorld) {
        step("un disque qui tourne à 33 tours") { pitch = Pitch() }
        step("personne ne touche le disque pendant $NUMBER ms") { (ms) -> frames(ms.toLong()) { it.free(FRAME_MS) } }
        step("un doigt tient le disque sans bouger pendant $NUMBER ms") { (ms) -> frames(ms.toLong()) { it.held(0f, FRAME_MS) } }
        step("un doigt pousse le disque à $NUMBER tours par minute pendant $NUMBER ms") { (rpm, ms) ->
            val degrees = rpm.toFloat() * Turntable.TURN / 60_000f * FRAME_MS
            frames(ms.toLong()) { it.held(degrees, FRAME_MS) }
        }
        speedSteps()
        platterSteps()
        leanSteps()
    }
}

private fun StepRegistry<MainSurLeDisqueWorld>.speedSteps() {
    step("le disque tourne à 33 tours") { assertEquals(1f, pitch.speed) }
    step("le disque tourne moins vite que 33 tours") { assertTrue(pitch.speed < 0.95f, "speed=${pitch.speed}") }
    step("le disque tourne plus vite que 33 tours") { assertTrue(pitch.speed > 1.05f, "speed=${pitch.speed}") }
    step("le disque tourne encore") { assertTrue(pitch.speed > 0.1f, "speed=${pitch.speed}") }
    step("le disque est presque arrêté") { assertTrue(pitch.speed in 0f..0.05f, "speed=${pitch.speed}") }
    step("le disque tourne à l'envers") { assertTrue(pitch.speed < 0f, "speed=${pitch.speed}") }
    step("la musique joue à sa vitesse normale") { assertEquals(1f, pitch.music) }
    step("la musique est plus lente et plus grave") { assertTrue(pitch.music in Pitch.SLOWEST..0.95f, "music=${pitch.music}") }
    step("la musique est plus rapide et plus aiguë") { assertTrue(pitch.music in 1.05f..Pitch.FASTEST, "music=${pitch.music}") }
    step("la musique joue au plus lent") { assertEquals(Pitch.SLOWEST, pitch.music) }
    step("la musique joue au plus vite") { assertEquals(Pitch.FASTEST, pitch.music) }
}

private fun StepRegistry<MainSurLeDisqueWorld>.platterSteps() {
    step("un disque de rayon $NUMBER vu de biais, deux fois moins haut que large, centré en $NUMBER $NUMBER") { (r, x, y) ->
        platter = Platter(x.toFloat(), y.toFloat(), r.toFloat(), squash = 0.5f, tilt = 0f)
    }
    step("le point $NUMBER $NUMBER est sur le disque, à $NUMBER degrés") { (x, y, degrees) ->
        assertTrue(platter.holds(x.toFloat(), y.toFloat()))
        assertEquals(degrees.toFloat(), platter.angleOf(x.toFloat(), y.toFloat()), 0.01f)
    }
    step("le point $NUMBER $NUMBER n'est pas sur le disque") { (x, y) -> assertFalse(platter.holds(x.toFloat(), y.toFloat())) }
    step("passer de $NUMBER à $NUMBER degrés fait tourner de $NUMBER degrés") { (from, to, turn) ->
        assertEquals(turn.toFloat(), Platter.turn(from.toFloat(), to.toFloat()), 0.01f)
    }
}

private fun StepRegistry<MainSurLeDisqueWorld>.leanSteps() {
    step("appuyé en $NUMBER $NUMBER le disque s'enfonce sans pencher") { (x, y) ->
        val (across, down) = platter.lean(x.toFloat(), y.toFloat())
        assertEquals(0f, across)
        assertTrue(down > 0f, "down=$down")
    }
    step("appuyé en $NUMBER $NUMBER le disque penche à (droite|gauche)") { (x, y, side) ->
        val across = platter.lean(x.toFloat(), y.toFloat()).first
        assertTrue(if (side == "droite") across > 0f else across < 0f, "across=$across")
    }
    step("appuyé en $NUMBER $NUMBER le disque s'enfonce plus qu'au centre") { (x, y) ->
        assertTrue(platter.lean(x.toFloat(), y.toFloat()).second > platter.lean(platter.x, platter.y).second)
    }
}
