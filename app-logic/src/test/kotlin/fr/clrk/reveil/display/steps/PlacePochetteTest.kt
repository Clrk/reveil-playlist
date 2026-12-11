package fr.clrk.reveil.display.steps

import fr.clrk.reveil.core.bdd.FeatureRunner
import fr.clrk.reveil.display.SleeveRain
import fr.clrk.reveil.display.SleeveSpot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.TestFactory

class PlacePochetteWorld {
    var first: SleeveSpot? = null
    var second: SleeveSpot? = null
    var seen: Set<SleeveSpot> = emptySet()
    var chosen: SleeveSpot? = null
}

class PlacePochetteTest {
    @TestFactory
    fun scenarios() = FeatureRunner.run("features/place-pochette.feature", ::PlacePochetteWorld) {
        step("le réveil démarre à l'instant \"(-?\\d+)\"") { (seed) -> first = SleeveSpot.forMorning(seed.toLong()) }
        step("on demande à nouveau la place pour l'instant \"(-?\\d+)\"") { (seed) -> second = SleeveSpot.forMorning(seed.toLong()) }
        step("les deux places sont identiques") { assertEquals(first, second) }
        step("on simule \"(\\d+)\" matins différents") { (n) ->
            seen = (0 until n.toInt()).map { SleeveSpot.forMorning(it.toLong() * 86_400_000L + 17L) }.toSet()
        }
        step("les trois places ont été choisies") { assertEquals(SleeveSpot.entries.toSet(), seen) }
        step("une place valide est choisie") { assertNotNull(first) }
        step("la pochette est posée sur \"([^\"]+)\"") { (name) -> chosen = spotOf(name) }
        step("elle ne reçoit pas d'ombres de gouttes") { assertEquals(SleeveRain.NONE, chosen!!.rain) }
        step("elle reçoit des ombres de gouttes \"([^\"]+)\"") { (dir) ->
            val expected = if (dir == "verticales") SleeveRain.VERTICAL else SleeveRain.HORIZONTAL
            assertEquals(expected, chosen!!.rain)
            assertTrue(chosen!!.rain != SleeveRain.NONE)
        }
    }

    private fun spotOf(name: String): SleeveSpot = when (name) {
        "mur-droite" -> SleeveSpot.RIGHT_WALL
        "mur-gauche" -> SleeveSpot.LEFT_WALL
        "a-plat" -> SleeveSpot.FLAT
        else -> error("Place inconnue : $name")
    }
}
